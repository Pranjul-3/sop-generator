#!/usr/bin/env bash
# Shares the running app through a temporary public HTTPS link (Cloudflare quick tunnel).
#
#   1. Start the app first:      ./dev.sh        (keep it running)
#   2. In a second terminal:     ./share.sh
#   3. Send the printed https://….trycloudflare.com link. Press Ctrl+C here to stop sharing.
#
# The link changes every time. It works only while this script, ./dev.sh and the laptop are on.
# Needs: cloudflared (brew install cloudflared). Only people with a user account can sign in.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
APP=http://localhost:5173
KEYCLOAK=http://localhost:8180
REALM=sop-generator
CLIENT=sop-web
LOG="$(mktemp -t sop-share)"

set -a; [[ -f "$ROOT/.env" ]] && source "$ROOT/.env"; set +a
ADMIN_USER="${KEYCLOAK_ADMIN_USER:-admin}"
ADMIN_PASSWORD="${KEYCLOAK_ADMIN_PASSWORD:-admin-change-me}"

command -v cloudflared >/dev/null || { echo "cloudflared is not installed: brew install cloudflared" >&2; exit 1; }
curl -sf -o /dev/null "$APP" || { echo "The app is not running on $APP. Start ./dev.sh first." >&2; exit 1; }
curl -sf -o /dev/null "$KEYCLOAK/realms/$REALM" || { echo "The login server is not running. Start ./dev.sh first." >&2; exit 1; }

# Adds or removes the tunnel address on the web client's allowed sign-in redirects.
# $1 = add | remove, $2 = https://….trycloudflare.com
update_client() {
  ACTION="$1" URL="$2" KEYCLOAK="$KEYCLOAK" REALM="$REALM" CLIENT="$CLIENT" \
  ADMIN_USER="$ADMIN_USER" ADMIN_PASSWORD="$ADMIN_PASSWORD" python3 - <<'PY'
import json, os, sys, urllib.parse, urllib.request as u
kc, realm, client = os.environ["KEYCLOAK"], os.environ["REALM"], os.environ["CLIENT"]
url, action = os.environ["URL"], os.environ["ACTION"]
def call(path, data=None, token=None, method=None, form=False):
    headers = {"Authorization": f"Bearer {token}"} if token else {}
    if data is not None:
        if form:
            data = urllib.parse.urlencode(data).encode(); headers["Content-Type"] = "application/x-www-form-urlencoded"
        else:
            data = json.dumps(data).encode(); headers["Content-Type"] = "application/json"
    with u.urlopen(u.Request(kc + path, data, headers, method=method)) as r:
        body = r.read()
        return json.loads(body) if body else None
try:
    token = call("/realms/master/protocol/openid-connect/token", {"grant_type": "password", "client_id": "admin-cli",
        "username": os.environ["ADMIN_USER"], "password": os.environ["ADMIN_PASSWORD"]}, form=True)["access_token"]
except Exception as e:
    sys.exit(f"Could not sign in to the Keycloak admin console ({e}). Set KEYCLOAK_ADMIN_USER / KEYCLOAK_ADMIN_PASSWORD in .env.")
c = call(f"/admin/realms/{realm}/clients?clientId={client}", token=token)[0]
redirect, origin = f"{url}/*", url
attrs = c.setdefault("attributes", {})
logout = [x for x in attrs.get("post.logout.redirect.uris", "").split("##") if x]
lists = {"redirectUris": c.get("redirectUris", []), "webOrigins": c.get("webOrigins", [])}
for key, value in (("redirectUris", redirect), ("webOrigins", origin)):
    items = [x for x in lists[key] if x != value]
    c[key] = items + [value] if action == "add" else items
logout = [x for x in logout if x != redirect] + ([redirect] if action == "add" else [])
attrs["post.logout.redirect.uris"] = "##".join(logout)
call(f"/admin/realms/{realm}/clients/{c['id']}", c, token=token, method="PUT")
PY
}

echo "Opening a tunnel to $APP …"
cloudflared tunnel --no-autoupdate --url "$APP" >"$LOG" 2>&1 &
TUNNEL_PID=$!

URL=""
for _ in $(seq 1 60); do
  URL="$(grep -oE 'https://[a-z0-9-]+\.trycloudflare\.com' "$LOG" | head -1 || true)"
  [[ -n "$URL" ]] && break
  kill -0 "$TUNNEL_PID" 2>/dev/null || { cat "$LOG" >&2; exit 1; }
  sleep 1
done
[[ -n "$URL" ]] || { echo "No tunnel link after 60 seconds. Log: $LOG" >&2; kill "$TUNNEL_PID"; exit 1; }

cleanup() {
  echo
  echo "Stopping the tunnel and removing $URL from the login server…"
  update_client remove "$URL" || true
  kill "$TUNNEL_PID" 2>/dev/null || true
  rm -f "$LOG"
}
trap cleanup EXIT INT TERM

update_client add "$URL"

echo
echo "  Share this link:  $URL"
echo
echo "  Your friend needs a user account: add them on the Users page first."
echo "  The link may take up to a minute to work. Press Ctrl+C to stop sharing."
wait "$TUNNEL_PID"
