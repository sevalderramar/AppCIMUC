#!/bin/sh
set -eu
# También puede ejecutarse explícitamente en el contenedor si el volumen ya existe.
# No borra bases/datos ni modifica la contraseña de un rol ya existente.
psql --set ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
    --set app_user="$PARTICIPACION_DB_USER" --set app_password="$PARTICIPACION_DB_PASSWORD" \
    --set app_db="$POSTGRES_DB" --set test_db="$PARTICIPACION_TEST_DB_NAME" <<'SQL'
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L NOSUPERUSER NOCREATEDB NOCREATEROLE', :'app_user', :'app_password')
WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = :'app_user') \gexec
SELECT format('CREATE DATABASE %I OWNER %I', :'app_db', :'app_user')
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = :'app_db') \gexec
SELECT format('ALTER DATABASE %I OWNER TO %I', :'app_db', :'app_user') \gexec
SELECT format('CREATE DATABASE %I OWNER %I', :'test_db', :'app_user')
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = :'test_db') \gexec
SELECT format('ALTER DATABASE %I OWNER TO %I', :'test_db', :'app_user') \gexec
SQL
for db in "$POSTGRES_DB" "$PARTICIPACION_TEST_DB_NAME"; do
    psql --set ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$db" \
        --set app_user="$PARTICIPACION_DB_USER" <<'SQL'
SELECT format('ALTER SCHEMA public OWNER TO %I', :'app_user') \gexec
SQL
done
