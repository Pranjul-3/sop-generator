# SOP Generator: Windows setup (for a person or an AI assistant)

> **Already installed from an older zip?** Follow [UPGRADE-WINDOWS.md](UPGRADE-WINDOWS.md) instead.

This guide installs and starts the SOP Generator on a **Windows 10/11** PC. It is written so an AI
coding assistant (for example Claude Code) can follow it step by step: every step has a command and
a check. Run all commands in **PowerShell**. Do not change any project code to make it start; if a
check fails, use the Troubleshooting table at the end.

## What runs

| Part | Where | Port |
|---|---|---|
| Web app (React, Vite dev server) | `frontend/` | http://localhost:5173 |
| API (Spring Boot, Java) | `backend/` | http://localhost:8090 |
| Login server (Keycloak, Docker) | `docker-compose.yml` | http://localhost:8180 |
| Database (PostgreSQL 17, Docker) | `docker-compose.yml` | localhost:5442 (this PC only) |
| PDF converter (Gotenberg, Docker) | `docker/gotenberg` | http://localhost:3000 |

`dev.ps1` starts all of it. It creates `.env` (settings and secrets) on the first run. **Never
share or commit `.env`.**

---

## Step 1: Install the tools (once)

Open **PowerShell as administrator** (Start → type PowerShell → right-click → Run as administrator).

```powershell
wsl --install
```
If it installs WSL, **restart the PC**, then open PowerShell as administrator again. If it says WSL
is already installed, continue.

```powershell
winget install -e --id EclipseAdoptium.Temurin.21.JDK --accept-package-agreements --accept-source-agreements
winget install -e --id OpenJS.NodeJS.LTS --accept-package-agreements --accept-source-agreements
winget install -e --id Git.Git --accept-package-agreements --accept-source-agreements
winget install -e --id Docker.DockerDesktop --accept-package-agreements --accept-source-agreements
```
**Restart the PC** after these installs (Docker Desktop needs it).

Then start **Docker Desktop** from the Start menu, accept the licence, skip sign-in, and wait until it
shows **Engine running**.

**Check** (open a NEW normal PowerShell window so the new tools are found):
```powershell
java -version        # expect 21 (17 or higher works)
node -v              # expect v22 or higher
npm.cmd -v           # any version number
docker info          # must not show an error
docker compose version
```

## Step 2: Choose the AI provider

The app needs one AI provider. Pick ONE:

- **A. Claude Code (default, no key needed).** Uses this PC's own Claude Code sign-in.
  ```powershell
  claude -p "Reply with the word OK"
  ```
  It must print `OK`. If `claude` is not found, install it:
  `irm https://claude.ai/install.ps1 | iex`, open a new PowerShell, run `claude`, type `/login`, sign in,
  then `/exit`, and repeat the check.
- **B. Google Gemini API key** (free tier at https://aistudio.google.com/apikey). Configure it in Step 4.

## Step 3: Unzip

Put `sop-generator.zip` in Downloads, then:
```powershell
cd $HOME\Downloads
Expand-Archive .\sop-generator.zip -DestinationPath . -Force
cd sop-generator
```
**Check:** `Test-Path .\dev.ps1` prints `True`.

## Step 4: First start (creates `.env`)

```powershell
powershell -ExecutionPolicy Bypass -File .\dev.ps1
```
On the first run it creates `.env` with random secrets (`KEYCLOAK_ADMIN_CLIENT_SECRET`,
`KC_DB_PASSWORD`), starts the Docker services (the first time downloads images and builds the PDF
converter: several minutes), installs the web app packages, and opens **two new PowerShell windows**:
one for the API, one for the web app. Keep both open.

**If you chose option B (Gemini):** stop everything (close the two windows), edit `.env` and set:
```
AI_PROVIDER=openai-compatible
OPENAI_COMPAT_BASE_URL=https://generativelanguage.googleapis.com/v1beta/openai
OPENAI_COMPAT_API_KEY=<the Gemini key>
OPENAI_COMPAT_MODEL=gemini-3.5-flash
```
(remove the `#` at the start of those lines; keep everything else), then run `dev.ps1` again.

## Step 5: Check that everything is up

Wait until the API window shows `SOP Generator ready` and the web app window shows
`Local: http://localhost:5173`. Then:

```powershell
docker compose ps                                                     # postgres (healthy), keycloak, gotenberg: Up
(Invoke-WebRequest -UseBasicParsing http://localhost:8090/actuator/health).Content   # {"status":"UP"}
(Invoke-WebRequest -UseBasicParsing http://localhost:8180/realms/sop-generator).StatusCode  # 200
(Invoke-WebRequest -UseBasicParsing http://localhost:3000/health).StatusCode               # 200
(Invoke-WebRequest -UseBasicParsing http://localhost:5173).StatusCode                      # 200
```
The API window's first lines also show the setup, for example
`AI provider=claude-cli …` and `Database | jdbc:postgresql://localhost:5442/sopgen`.

## Step 6: First sign-in

Open **http://localhost:5173** in a browser.

| | |
|---|---|
| Email | `admin@example.com` |
| Temporary password | `ChangeMe-12345!` |

Choose a new password (10–64 characters, with an uppercase letter, a lowercase letter, a digit and a
symbol). Then open **Users → Add User**, add the real person as **Admin**, copy their sign-in
details, sign in as them, and delete `admin@example.com`.

Keycloak's own admin console (rarely needed): http://localhost:8180/admin, user `admin`, password
`admin-change-me` (unless `KEYCLOAK_ADMIN_USER` / `KEYCLOAK_ADMIN_PASSWORD` are set in `.env`).

## Daily use

- **Start:** open Docker Desktop (wait for Engine running), then in the `sop-generator` folder:
  `powershell -ExecutionPolicy Bypass -File .\dev.ps1`
- **Stop:** close the two extra PowerShell windows. Optionally `docker compose stop`.
- **Data** (SOPs and users) is kept in Docker volumes and survives restarts. **Never run
  `docker compose down -v`**: the `-v` deletes all data.
- **Logs:** `backend\logs\sop-generator.log` (errors only: `sop-generator-error.log`). An error toast
  in the app shows a `Ref` code; search the log for it: `Select-String -Path backend\logs\*.log -Pattern <Ref>`.
- `share.sh` (public link) is for macOS only and is not needed here.

---

## Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| `java`, `node`, `npm` or `docker` "is not recognized" | New tools not on PATH yet | Open a new PowerShell window; if still missing, restart the PC |
| "running scripts is disabled on this system" | Execution policy | Use exactly `powershell -ExecutionPolicy Bypass -File .\dev.ps1`. For npm in your own window: `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned` |
| "Docker is not running" | Docker Desktop not started | Start Docker Desktop and wait for **Engine running** |
| Docker says WSL is missing or outdated | WSL 2 not ready | `wsl --update` in an administrator PowerShell, then restart |
| "Claude Code not found" | Option A chosen but `claude` missing | Install and sign in (Step 2), or switch to option B |
| "Port … is already allocated" / API window: "Port 8090 was already in use" | Another program uses 3000, 5173, 5442, 8090 or 8180 | Find it: `Get-NetTCPConnection -LocalPort 8090 -State Listen` then `Stop-Process -Id <OwningProcess>`; or change `DB_PORT` in `.env` for 5442 |
| Sign-in page shows "Invalid parameter: redirect_uri" | Opened the app at another address | Use exactly http://localhost:5173 |
| "Cannot reach the server" in the app | API window stopped with an error | Read the API window; usually Java missing/too old or a port in use |
| "The AI provider failed…" | Claude Code not signed in, or wrong Gemini key | Run `claude -p "Reply with the word OK"`, or check `OPENAI_COMPAT_API_KEY` |
| "The AI service's usage limit was reached" | Free Gemini limits | Wait a minute and retry |
| PDF download fails | Gotenberg not running | `docker compose up -d gotenberg` |
| Keycloak keeps restarting in `docker compose ps` | Database not ready or wrong `KC_DB_PASSWORD` | `docker compose logs keycloak --tail 50`. On a brand-new install only: `docker compose down -v` then start again (this deletes data) |
| First build of `gotenberg` fails while downloading | Network/proxy | Retry `dev.ps1`; corporate proxies may block Docker downloads |

## Rules for an AI assistant following this guide

- Do not edit source code, `docker-compose.yml` or `dev.ps1` to make things start; fix the environment.
- Do not print, copy or commit the contents of `.env`.
- Never run `docker compose down -v`, `docker volume rm` or `docker system prune` unless the user
  explicitly asks to delete all data.
- If a step fails and the table does not cover it, stop and show the user the exact error message.
