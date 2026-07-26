#!/usr/bin/env bash
# Creates/updates the per-service database credential Secrets directly in the
# cluster. Passwords are never written to a file or committed to git — they
# are either read from environment variables or generated randomly here.
set -euo pipefail

# Note: Postgres only applies POSTGRES_USER/POSTGRES_PASSWORD on first init of
# an empty data directory. If a database already has data and you rotate its
# password here, also run `ALTER USER <user> WITH PASSWORD '<new password>';`
# inside the corresponding *-db-0 pod, then restart the matching API Deployment.

NAMESPACE=devops-project

create_secret() {
  local service="$1" username="$2" password_var="$3"
  local password="${!password_var:-$(openssl rand -base64 24 | tr -d '/+=' | cut -c1-24)}"

  kubectl create secret generic "${service}-db-credentials" \
    --namespace "$NAMESPACE" \
    --from-literal=username="$username" \
    --from-literal=password="$password" \
    --dry-run=client -o yaml | kubectl apply -f -
}

create_secret products products PRODUCTS_DB_PASSWORD
create_secret cart cart CART_DB_PASSWORD
create_secret orders orders ORDERS_DB_PASSWORD
