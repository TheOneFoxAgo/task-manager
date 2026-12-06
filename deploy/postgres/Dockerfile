FROM postgres:17-alpine

COPY deploy/postgres/migrate.sh /usr/local/bin/task-manager-migrate
COPY backend/migrations/*.sql /migrations/

USER postgres

ENTRYPOINT ["/bin/sh", "/usr/local/bin/task-manager-migrate"]
