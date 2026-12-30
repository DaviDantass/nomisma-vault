#!/usr/bin/env bash
# Walks through the main flow of a running API and checks each result. Also used as the CI smoke test.
# Requires ADMIN_EMAIL and ADMIN_PASSWORD, the same values the API started with.
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8082}"
: "${ADMIN_EMAIL:?set ADMIN_EMAIL}" "${ADMIN_PASSWORD:?set ADMIN_PASSWORD}"
RUN="$(date +%s)"
BODY="$(mktemp)"
trap 'rm -f "$BODY"' EXIT

# request <expected status> <method> <path> <token or -> [json]
request() {
  local expected="$1" method="$2" path="$3" token="$4" json="${5:-}" status
  local args=(-s -o "$BODY" -w '%{http_code}' -X "$method" "$BASE_URL$path")
  [[ "$token" != "-" ]] && args+=(-H "Authorization: Bearer $token")
  [[ -n "$json" ]] && args+=(-H 'Content-Type: application/json' -d "$json")
  status="$(curl "${args[@]}")" || true
  if [[ "$status" != "$expected" ]]; then
    echo "FAILED: $method $path returned $status instead of $expected" >&2
    cat "$BODY" >&2
    exit 1
  fi
  echo "ok  $status  $method $path"
}
field() { grep -oE "\"$1\":(\"[^\"]*\"|[^,}]*)" "$BODY" | head -1 | cut -d: -f2- | tr -d '"'; }
expect() {
  [[ "$(field "$1")" == "$2" ]] || { echo "FAILED: $1 is $(field "$1"), expected $2" >&2; exit 1; }
  echo "    $1 = $2"
}

echo "== Waiting for the API"
for _ in $(seq 60); do
  curl -sf "$BASE_URL/actuator/health" >/dev/null && break
  sleep 1
done
request 200 GET /actuator/health -

echo "== The administrator registers an asset"
request 200 POST /api/v1/auth/login - "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}"
ADMIN="$(field token)"
ASSET_JSON="\"ticker\":\"DEMO$RUN\",\"name\":\"Demo\",\"categoryId\":1"
request 201 POST /api/v1/assets "$ADMIN" "{$ASSET_JSON,\"currentPrice\":40}"
ASSET="$(field id)"

echo "== A person signs up and opens a portfolio"
request 401 GET /api/v1/me -
request 201 POST /api/v1/auth/register - "{\"name\":\"Demo\",\"email\":\"demo$RUN@example.com\",\"password\":\"demo-password\"}"
request 200 POST /api/v1/auth/login - "{\"email\":\"demo$RUN@example.com\",\"password\":\"demo-password\"}"
USER="$(field token)"
request 403 DELETE "/api/v1/assets/$ASSET" "$USER"
request 201 POST /api/v1/me/portfolios "$USER" '{"name":"Demo"}'
PORTFOLIO="/api/v1/me/portfolios/$(field id)"

echo "== Trades entered out of order still give the right average price"
trade() { echo "{\"assetId\":$ASSET,\"type\":\"$1\",\"quantity\":$2,\"price\":$3,\"transactionDate\":\"$4\",\"fees\":0}"; }
request 201 POST "$PORTFOLIO/transactions" "$USER" "$(trade BUY 10 40 2026-02-10)"
request 201 POST "$PORTFOLIO/transactions" "$USER" "$(trade SELL 5 40 2026-03-10)"
request 201 POST "$PORTFOLIO/transactions" "$USER" "$(trade BUY 10 10 2026-01-10)"
request 200 GET "$PORTFOLIO/investments" "$USER"
expect averagePrice 25
expect quantity 15
request 400 POST "$PORTFOLIO/transactions" "$USER" "$(trade SELL 100 40 2026-03-11)"

echo "== An alert fires when the price is recorded"
request 201 POST /api/v1/me/alerts "$USER" "{\"assetId\":$ASSET,\"targetPrice\":50,\"condition\":\"ABOVE\"}"
ALERT="$(field id)"
request 200 PUT "/api/v1/assets/$ASSET" "$ADMIN" "{$ASSET_JSON,\"currentPrice\":50}"
request 200 GET "/api/v1/me/alerts/$ALERT" "$USER"
expect isActive false
request 200 GET /api/v1/me/dashboard "$USER"

echo "Demo finished"
