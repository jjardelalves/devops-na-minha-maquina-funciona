#!/usr/bin/env bash
# Demonstração integrada — products -> cart -> orders -> métricas.
# Idempotente: pode ser rodado várias vezes seguidas sem falhar.
# Uso: ./docs/apresentacao/demo.sh   (a partir da raiz do repositório)
# Pré-requisito: as imagens products/cart/orders precisam existir localmente com as
# tags usadas no docker-compose.prod.yml (build local com `docker build -t
# ghcr.io/devops-ensino/devops-project-na-minha-maquina-funciona/<servico>:latest
# ./<servico>`) ou autenticação no GHCR (ver README.md, "Authenticate with GitHub
# Container Registry") para puxar as publicadas. Validado end-to-end em 2026-07-26.
set -euo pipefail

PRODUCTS_URL="http://localhost:8001"
CART_URL="http://localhost:8002"
ORDERS_URL="http://localhost:8003"
GRAFANA_URL="http://localhost:3000"
PAUSE="${DEMO_PAUSE:-2}"   # segundos entre etapas; export DEMO_PAUSE=0 para rodar sem pausas

step() {
  echo
  echo "=================================================================="
  echo "  $1"
  echo "=================================================================="
  sleep "$PAUSE"
}

need() {
  command -v "$1" >/dev/null 2>&1 || { echo "Erro: '$1' é necessário e não foi encontrado no PATH." >&2; exit 1; }
}

need curl
need jq

# --- 0. Sobe o ambiente (idempotente: docker compose up é seguro rodar de novo) ---
step "0/6 — Subindo o ambiente (docker compose)"
docker network inspect devops-network >/dev/null 2>&1 || docker network create devops-network
docker compose -f docker-compose.prod.yml up -d

step "Aguardando os health checks dos 3 serviços"
for i in $(seq 1 30); do
  p=$(curl -s -o /dev/null -w "%{http_code}" "$PRODUCTS_URL/health" || true)
  c=$(curl -s -o /dev/null -w "%{http_code}" "$CART_URL/health" || true)
  o=$(curl -s -o /dev/null -w "%{http_code}" "$ORDERS_URL/health" || true)
  if [ "$p" = "200" ] && [ "$c" = "200" ] && [ "$o" = "200" ]; then
    echo "products=$p cart=$c orders=$o — todos de pé."
    break
  fi
  echo "aguardando... (products=$p cart=$c orders=$o, tentativa $i/30)"
  sleep 2
done

# --- 1. Products: cria um produto novo (idempotente: usa timestamp no nome) ---
step "1/6 — Products: criando um produto"
PRODUCT_NAME="Demo Teclado $(date +%s)"
PRODUCT_JSON=$(curl -s -X POST "$PRODUCTS_URL/products" \
  -H "Content-Type: application/json" \
  -d "{\"name\": \"$PRODUCT_NAME\", \"description\": \"Produto criado pela demo integrada\", \"price\": 250.0, \"stock\": 20}")
echo "$PRODUCT_JSON" | jq .
PRODUCT_ID=$(echo "$PRODUCT_JSON" | jq -r '.id')
echo "-> produto criado: id=$PRODUCT_ID"

# --- 2. Cart: adiciona esse produto ao carrinho de um usuário de demonstração ---
step "2/6 — Cart: adicionando o produto ao carrinho (usuário 999)"
DEMO_USER_ID=999
curl -s -X POST "$CART_URL/cart/$DEMO_USER_ID/$PRODUCT_ID" \
  -H "Content-Type: application/json" \
  -d '{"quantity": 2}' | jq .

echo "-> conteúdo atual do carrinho do usuário $DEMO_USER_ID:"
curl -s "$CART_URL/cart/$DEMO_USER_ID" | jq .

# --- 3. Orders: cria o pedido a partir do carrinho (valida e debita estoque, limpa o carrinho) ---
step "3/6 — Orders: criando o pedido a partir do carrinho"
ORDER_JSON=$(curl -s -X POST "$ORDERS_URL/orders?userId=$DEMO_USER_ID")
echo "$ORDER_JSON" | jq .
ORDER_ID=$(echo "$ORDER_JSON" | jq -r '.id')
echo "-> pedido criado: id=$ORDER_ID, status=$(echo "$ORDER_JSON" | jq -r '.status')"

# --- 4. Orders: avança o status do pedido (CREATED -> PAID -> SHIPPED -> DELIVERED) ---
step "4/6 — Orders: avançando o status do pedido"
for _ in 1 2 3; do
  STATUS_JSON=$(curl -s -X PATCH "$ORDERS_URL/orders/$ORDER_ID/status")
  echo "-> novo status: $(echo "$STATUS_JSON" | jq -r '.status')"
  sleep 1
done

# --- 5. Gera uma carga leve para mover as métricas ---
step "5/6 — Gerando carga leve (~10s) para mover as métricas no Grafana"
END=$((SECONDS + 10))
while [ $SECONDS -lt $END ]; do
  curl -s -o /dev/null "$PRODUCTS_URL/products"
  curl -s -o /dev/null "$PRODUCTS_URL/products/$PRODUCT_ID"
  curl -s -o /dev/null "$ORDERS_URL/orders"
  curl -s -o /dev/null -w "" "$PRODUCTS_URL/products/999999999" || true   # gera um 404 de propósito
done
echo "-> carga gerada."

# --- 6. Aponta para onde ver as métricas se movendo ---
step "6/6 — Observabilidade"
echo "Abra o Grafana em $GRAFANA_URL (login admin/admin123)"
echo "Dashboard: Dashboards -> Microsserviços — Visão Consolidada"
echo "Métricas cruas por serviço:"
echo "  $PRODUCTS_URL/actuator/prometheus"
echo "  $CART_URL/actuator/prometheus"
echo "  $ORDERS_URL/actuator/prometheus"
echo
echo "Demonstração concluída."
