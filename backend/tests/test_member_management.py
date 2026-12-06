"""Run against a migrated test database specified by DATABASE_URL."""
import hashlib
import json
import os
import unittest
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from tempfile import TemporaryDirectory
from uuid import uuid4

import psycopg
from argon2 import PasswordHasher
from fastapi.testclient import TestClient

from main import create_app


class MemberManagementTest(unittest.TestCase):
    def test_member_lifecycle(self):
        team = f"team-{uuid4().hex}"
        other = f"other-{uuid4().hex}"
        digest = hashlib.sha256(b"admin-password").hexdigest()
        owner = ("owner", digest)
        guest = ("guest", digest)
        password = "member-password"
        member_digest = hashlib.sha256(password.encode()).hexdigest()
        root = f"/api/v1/teams/{team}/members"
        other_root = f"/api/v1/teams/{other}/members"
        with TemporaryDirectory() as folder, psycopg.connect(os.environ["DATABASE_URL"]) as db:
            config = Path(folder) / "config.json"
            hashed = PasswordHasher().hash(digest)
            config.write_text(json.dumps({"admins": [
                {"login": login, "password_hash": hashed} for login in ("owner", "guest")
            ]}))
            try:
                with TestClient(create_app(config)) as client:
                    for name, auth in ((team, owner), (other, guest)):
                        response = client.post("/api/v1/teams", auth=auth, json={
                            "name": name, "creatorName": "Founder", "members": ["Founder"]
                        })
                        self.assertEqual(response.status_code, 201)
                    def add():
                        return client.post(root, auth=owner, json={"name": "Alex"})
                    with ThreadPoolExecutor(2) as pool:
                        results = [f.result() for f in [pool.submit(add), pool.submit(add)]]
                    self.assertEqual(sorted(r.status_code for r in results), [201, 409])
                    self.assertEqual(client.post(other_root, auth=guest, json={"name":"Alex"}).status_code, 201)
                    item = root + "/Alex"
                    token = client.post(item + "/invite", auth=owner).json()["token"]
                    accept = "/api/v1/auth/invite/" + token
                    self.assertEqual(client.post(accept, json={"password":password}).status_code, 200)
                    for method, url, body in (("POST",root,{"name":"X"}), ("PATCH",item,{"name":"X"}), ("DELETE",item,None)):
                        for auth, expected in ((None,401),(guest,403),(("Alex",member_digest),403)):
                            self.assertEqual(client.request(method,url,json=body,auth=auth).status_code, expected)
                        missing = url.replace(team, "missing-" + team)
                        self.assertEqual(client.request(method,missing,json=body,auth=owner).status_code, 404)
                    self.assertEqual(client.post(root,auth=owner,json={"name":""}).status_code, 400)
                    self.assertEqual(client.patch(item,auth=owner,json={"name":"x"*101}).status_code, 400)
                    self.assertEqual(client.patch(item,auth=owner,json={"name":"Founder"}).status_code, 409)
                    renamed = client.patch(item,auth=owner,json={"name":"Alice"})
                    self.assertEqual((renamed.status_code,renamed.json()), (200,{"name":"Alice"}))
                    self.assertEqual(client.patch(item,auth=owner,json={"name":"X"}).status_code, 404)
                    self.assertEqual(client.get(root,auth=("Alice",member_digest)).status_code, 200)
                    self.assertEqual(client.delete(item,auth=owner).status_code, 404)
                    removed = client.delete(root+"/Alice",auth=owner)
                    self.assertEqual((removed.status_code, removed.content), (204,b""))
                    self.assertEqual(client.post(accept,json={"password":password}).status_code, 404)
                    self.assertIn({"name":"Alex"}, client.get(other_root,auth=guest).json())
            finally:
                db.execute("DELETE FROM team WHERE name IN (%s,%s)", (team, other))
