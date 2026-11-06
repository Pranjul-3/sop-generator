#!/usr/bin/env bash
# Starts everything for local use on macOS/Linux: database + login server + PDF converter (Docker),
# the Spring Boot API and the React app. Windows: use dev.ps1.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"

# First run: create .env from the example with a fresh random secret.
if [[ ! -f "$ROOT/.env" ]]; then
  SECRET="$(LC_ALL=C tr -dc 'A-Za-z0-9' </dev/urandom | head -c 40)"
  sed "s/^KEYCLOAK_ADMIN_CLIENT_SECRET=.*/KEYCLOAK_ADMIN_CLIENT_SECRET=$SECRET/" "$ROOT/.env.example" > "$ROOT/.env"
  echo "Created .env with a new secret."
fi
# Keycloak's database password: added to older .env files too (empty or missing).
if ! grep -qE '^KC_DB_PASSWORD=.+' "$ROOT/.env"; then
  KC_PASS="$(LC_ALL=C tr -dc 'A-Za-z0-9' </dev/urandom | head -c 32)"
  grep -v '^KC_DB_PASSWORD=' "$ROOT/.env" > "$ROOT/.env.tmp" && mv "$ROOT/.env.tmp" "$ROOT/.env"
  printf '\n# Keycloak database password (generated)\nKC_DB_PASSWORD=%s\n' "$KC_PASS" >> "$ROOT/.env"
  echo "Added KC_DB_PASSWORD to .env."
fi
set -a; source "$ROOT/.env"; set +a

# Find Claude Code: PATH, the native installer, then the newest VS Code extension binary.
if [[ -z "${CLAUDE_CLI_PATH:-}" ]]; then
  CLAUDE_CLI_PATH="$(command -v claude || true)"
  for candidate in "$HOME/.local/bin/claude" "$HOME/.claude/local/claude"; do
    [[ -z "$CLAUDE_CLI_PATH" && -x "$candidate" ]] && CLAUDE_CLI_PATH="$candidate"
  done
  if [[ -z "$CLAUDE_CLI_PATH" ]]; then
    CLAUDE_CLI_PATH="$(ls -d "$HOME"/.vscode/extensions/anthropic.claude-code-*/resources/native-binary/claude 2>/dev/null | sort -V | tail -1 || true)"
  fi
fi
if [[ "${AI_PROVIDER:-claude-cli}" == "claude-cli" && -z "$CLAUDE_CLI_PATH" ]]; then
  echo "Claude Code not found. Install it (https://claude.com/claude-code) and sign in, or set CLAUDE_CLI_PATH in .env." >&2
  exit 1
fi
export CLAUDE_CLI_PATH

for tool in java node npm docker; do
  if ! command -v "$tool" >/dev/null 2>&1; then
    echo "$tool was not found. Install it (see SETUP.md), then open a new terminal." >&2
    exit 1
  fi
done
if ! docker info >/dev/null 2>&1; then
  echo "Docker is not running. Open Docker Desktop, wait until it says running, then try again." >&2
  exit 1
fi

echo "Starting the database, login server and PDF converter (Docker)…"
docker compose -f "$ROOT/docker-compose.yml" up -d --build

echo "Waiting for the database…"
for _ in $(seq 1 30); do
  docker compose -f "$ROOT/docker-compose.yml" exec -T postgres pg_isready -U "${DB_USER:-sopgen}" >/dev/null 2>&1 && break
  sleep 2
done

echo "Waiting for the login server…"
for _ in $(seq 1 60); do
  curl -sf http://localhost:8180/realms/sop-generator/.well-known/openid-configuration >/dev/null && break
  sleep 3
done

if [[ ! -d "$ROOT/frontend/node_modules" ]]; then
  echo "Installing web app packages (first run only)…"
  (cd "$ROOT/frontend" && npm install --no-fund --no-audit)
fi

trap 'kill 0' EXIT INT TERM
echo "Starting API on http://localhost:8090 (Swagger: /swagger-ui.html)…"
(cd "$ROOT/backend" && ./mvnw -q spring-boot:run) &
echo "Starting web app on http://localhost:5173 …"
(cd "$ROOT/frontend" && npm run dev) &
wait
