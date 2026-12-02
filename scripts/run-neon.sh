#!/usr/bin/env bash
# Run the existing console application against the shared Neon training database.
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."

if [[ ! -f .env ]]; then
    echo "Copy .env.example to .env and fill in the Neon connection details." >&2
    exit 1
fi
set -a
source .env
set +a

if [[ -z "${JDBC_URL:-}" || "$JDBC_URL" != jdbc:postgresql://* || "$JDBC_URL" == *example.invalid* ]]; then
    echo "Set JDBC_URL in .env to the Neon JDBC URL (jdbc:postgresql://...)." >&2
    exit 1
fi
if [[ -z "${POSTGRES_USER:-}" || "$POSTGRES_USER" == your_neon_user || -z "${POSTGRES_PASSWORD:-}" ]]; then
    echo "Set POSTGRES_USER and POSTGRES_PASSWORD in .env using the Neon database credentials." >&2
    exit 1
fi

echo "Starting Classroom Rental App using the configured Neon training database."
exec mvn compile exec:java
