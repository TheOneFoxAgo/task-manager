#!/bin/sh
set -eu
umask 077

root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
work_dir=$(mktemp -d)
project="task-manager-smoke-$(date +%s)-$$"
port=${SMOKE_HTTPS_PORT:-18443}
db_password=$(openssl rand -hex 24)
login_password=$(openssl rand -hex 12)

compose() {
    POSTGRES_DB=taskmanager POSTGRES_USER=taskmanager \
        POSTGRES_PASSWORD="$db_password" \
        HTTPS_BIND_ADDRESS=127.0.0.1 HTTPS_PORT="$port" \
        ADMIN_CONFIG_DIR="$work_dir/admins" \
        TLS_CERT_DIR="$work_dir/tls" \
        docker compose --env-file "$work_dir/.env" \
        -f "$root/compose.yaml" -p "$project" "$@"
}

cleanup() {
    result=$?
    trap - EXIT INT TERM

    if [ "$result" -ne 0 ]; then
        compose ps -a >&2 || true
        compose logs --no-color >&2 || true
    fi

    compose down --volumes --remove-orphans >&2 || true

    rm -f -- "$work_dir/.env" \
        "$work_dir/admins/config.json" \
        "$work_dir/admins/config.new.json" \
        "$work_dir/admins/original.json" \
        "$work_dir/tls/privkey.pem" \
        "$work_dir/tls/fullchain.pem"

    rmdir "$work_dir/admins" "$work_dir/tls" "$work_dir" \
        2>/dev/null || true

    exit "$result"
}

trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

mkdir -m 755 "$work_dir/admins"
mkdir "$work_dir/tls"
: > "$work_dir/.env"

openssl req -x509 -newkey rsa:2048 -nodes -days 1 \
    -subj '/CN=localhost' \
    -addext 'subjectAltName=DNS:localhost,IP:127.0.0.1' \
    -keyout "$work_dir/tls/privkey.pem" \
    -out "$work_dir/tls/fullchain.pem" 2>/dev/null

compose config --quiet
compose build

compose run --rm -T --no-deps \
    -e SMOKE_PASSWORD="$login_password" backend python -c '
import json
import os
from hashlib import sha256
from argon2 import PasswordHasher

digest = sha256(os.environ["SMOKE_PASSWORD"].encode()).hexdigest()
print(json.dumps({
    "admins": [{
        "login": "smoke-admin",
        "password_hash": PasswordHasher().hash(digest)
    }]
}))
' > "$work_dir/admins/config.json"

chmod 644 "$work_dir/admins/config.json"

compose up -d

base="https://127.0.0.1:$port"
login_url="$base/api/v1/auth/admin/login"
login_body=$(printf '{"login":"smoke-admin","password":"%s"}' "$login_password")

request_code() {
    curl --silent --show-error --connect-timeout 2 --max-time 10 \
        --cacert "$work_dir/tls/fullchain.pem" \
        --output /dev/null --write-out '%{http_code}' "$@"
}

expect_code() {
    expected=$1
    shift
    actual=$(request_code "$@")

    if [ "$actual" != "$expected" ]; then
        echo "Expected HTTP $expected, got $actual" >&2
        exit 1
    fi
}

login_code() {
    expect_code "$1" -H 'Content-Type: application/json' \
        --data "$login_body" "$login_url"
}

wait_for_api() {
    for attempt in $(seq 1 30); do
        if [ "$(request_code -H 'Content-Type: application/json' \
            --data "$login_body" "$login_url" 2>/dev/null || true)" = 200 ]; then
            return 0
        fi
        sleep 2
    done

    echo "HTTPS API did not become ready" >&2
    return 1
}

wait_for_api

echo "Checking HTTPS and authentication"

expect_code 401 -H 'Content-Type: application/json' \
    --data '{"login":"smoke-admin","password":"wrong-password"}' "$login_url"

expect_code 400 -H 'Content-Type: application/json' \
    --data '{}' "$login_url"

expect_code 404 "$base/"

echo "Checking administrator configuration reload"

cp -p "$work_dir/admins/config.json" "$work_dir/admins/original.json"

printf '%s\n' '{"admins":[]}' > "$work_dir/admins/config.new.json"
chmod 644 "$work_dir/admins/config.new.json"
mv "$work_dir/admins/config.new.json" "$work_dir/admins/config.json"

login_code 401

mv "$work_dir/admins/original.json" "$work_dir/admins/config.json"

login_code 200

db_sql() {
    compose exec -T -e PGPASSWORD="$db_password" db \
        psql -X -h 127.0.0.1 -U taskmanager -d taskmanager \
        -Atq --set=ON_ERROR_STOP=1 -c "$1"
}

echo "Checking database schema and migrations"

tables=$(db_sql "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_name IN ('team', 'team_member', 'task', 'task_recipient', 'invite', 'notification');")
[ "$tables" = 6 ] || exit 1

set -- "$root"/backend/migrations/*.sql
expected_migrations=$#

[ "$(db_sql 'SELECT count(*) FROM schema_migrations;')" = "$expected_migrations" ]

echo "Checking team creation through HTTPS"

digest=$(printf '%s' "$login_password" | sha256sum | cut -d ' ' -f 1)

expect_code 201 --user "smoke-admin:$digest" \
    -H 'Content-Type: application/json' \
    --data '{"name":"smoke team","members":["Founder","Member"],"creatorName":"Founder"}' \
    "$base/api/v1/teams"

expect_code 200 --user "smoke-admin:$digest" \
    "$base/api/v1/teams/smoke%20team/members"

[ "$(db_sql "SELECT count(*) FROM team WHERE name = 'smoke team';")" = 1 ]

echo "Checking repeated migration execution"

compose run --rm -T --no-deps migrate

[ "$(db_sql 'SELECT count(*) FROM schema_migrations;')" = "$expected_migrations" ]

echo "Checking data persistence after PostgreSQL recreation"

compose stop nginx backend
compose up -d --no-deps --force-recreate --wait --wait-timeout 60 db

[ "$(db_sql 'SELECT count(*) FROM schema_migrations;')" = "$expected_migrations" ]

[ "$(db_sql "SELECT count(*) FROM team WHERE name = 'smoke team';")" = 1 ]

compose up -d
wait_for_api

expect_code 200 --user "smoke-admin:$digest" \
    "$base/api/v1/teams/smoke%20team/members"

echo "Deployment smoke test passed"
