#!/usr/bin/env bash
set -Eeuo pipefail

database_host="${LAUNDRY_DB_HOST:-db}"
database_port="${LAUNDRY_DB_PORT:-3306}"
maximum_attempts="${LAUNDRY_DB_WAIT_ATTEMPTS:-60}"

for ((attempt = 1; attempt <= maximum_attempts; attempt++)); do
    if (echo >"/dev/tcp/${database_host}/${database_port}") >/dev/null 2>&1; then
        echo "MySQL is reachable at ${database_host}:${database_port}. Starting Tomcat."
        exec "$@"
    fi

    echo "Waiting for MySQL at ${database_host}:${database_port} (${attempt}/${maximum_attempts})..."
    sleep 2
done

echo "MySQL did not become reachable at ${database_host}:${database_port}." >&2
exit 1
