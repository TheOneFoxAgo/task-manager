#!/bin/sh
set -eu

export LC_ALL=C
: "${PGHOST:?Set PGHOST}"
: "${PGDATABASE:?Set PGDATABASE}"
: "${PGUSER:?Set PGUSER}"

cd "${MIGRATIONS_DIR:-/migrations}"

set -- ./*.sql
if [ ! -f "$1" ]; then
    echo "No SQL migrations found" >&2
    exit 1
fi

script=$(mktemp)
trap 'rm -f "$script"' EXIT

{
    printf '%s\n' \
        'CREATE TABLE IF NOT EXISTS public.schema_migrations (' \
        '    version TEXT PRIMARY KEY,' \
        '    filename TEXT NOT NULL UNIQUE,' \
        '    checksum TEXT NOT NULL,' \
        '    applied_at TIMESTAMPTZ NOT NULL DEFAULT NOW()' \
        ');'

    for file in "$@"; do
        name=${file#./}

        case "$name" in
            *[!A-Za-z0-9_.-]*)
                echo "Invalid migration filename: $name" >&2
                exit 1
                ;;
            [0-9][0-9][0-9]_?*.sql) ;;
            *)
                echo "Invalid migration name: $name" >&2
                exit 1
                ;;
        esac

        version=${name%%_*}
        checksum=$(sha256sum "$file")
        checksum=${checksum%% *}

        printf "SELECT EXISTS (SELECT 1 FROM public.schema_migrations WHERE version = '%s') AS applied %s\n" \
            "$version" '\gset'

        printf '%s\n' '\if :applied'
        printf '\\echo Already applied %s\n' "$name"
        printf '%s\n' '\else'
        printf '\\echo Applying %s\n' "$name"
        printf '\\i %s\n' "$name"
        printf "INSERT INTO public.schema_migrations (version, filename, checksum) VALUES ('%s', '%s', '%s');\n" \
            "$version" "$name" "$checksum"
        printf '%s\n' '\endif'
    done
} > "$script"

psql -X --no-password --set=ON_ERROR_STOP=1 \
    --single-transaction --file="$script"
