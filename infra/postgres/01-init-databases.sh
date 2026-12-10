#!/usr/bin/env bash
set -euo pipefail

SERVICE_DB_PASSWORD="${SERVICE_DB_PASSWORD:-store_saas_dev}"

# Pair format: "<database>:<username>"
SERVICES=(
  "user_db:user_svc"
  "access_control_db:access_control_svc"
  "business_db:business_svc"
  "subscription_db:subscription_svc"
  "reference_data_db:reference_data_svc"
  "media_db:media_svc"
  "product_db:product_svc"
  "partner_db:partner_svc"
  "purchase_db:purchase_svc"
  "inventory_db:inventory_svc"
  "sales_db:sales_svc"
  "payment_db:payment_svc"
  "reporting_db:reporting_svc"
  "notification_db:notification_svc"
)

for entry in "${SERVICES[@]}"; do
  IFS=":" read -r db_name db_user <<< "$entry"

  echo "Initializing database '$db_name' and user '$db_user'..."

  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
    -v db_name="$db_name" \
    -v db_user="$db_user" \
    -v db_password="$SERVICE_DB_PASSWORD" <<-'EOSQL'
      SELECT format(
        'CREATE ROLE %I WITH LOGIN PASSWORD %L',
        :'db_user',
        :'db_password'
      )
      WHERE NOT EXISTS (
        SELECT 1 FROM pg_roles WHERE rolname = :'db_user'
      )
      \gexec

      SELECT format(
        'CREATE DATABASE %I OWNER %I',
        :'db_name',
        :'db_user'
      )
      WHERE NOT EXISTS (
        SELECT 1 FROM pg_database WHERE datname = :'db_name'
      )
      \gexec
EOSQL

  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$db_name" \
    -v db_user="$db_user" <<-'EOSQL'
      SELECT format('ALTER SCHEMA public OWNER TO %I', :'db_user') \gexec
      SELECT format('GRANT ALL ON SCHEMA public TO %I', :'db_user') \gexec
EOSQL
done

echo "All 14 service databases initialized successfully."
