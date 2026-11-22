# SOP Generator: upgrading an existing Windows install

Use this guide when the SOP Generator is **already set up** on this PC from an older zip and a newer
`sop-generator.zip` has arrived. For a first install, use [SETUP-WINDOWS.md](SETUP-WINDOWS.md) instead.

It is written so an AI coding assistant (for example Claude Code) can follow it step by step. Run every
command in **PowerShell**. Do not change any project code; if a step fails, stop and show the user the
exact error.

## What this version adds

- An **Approver** role: one approver reviews submitted SOPs and approves them or rejects them with a reason.
- Review comments on SOP lines, with replies, and an AI summary of long discussions.
- Download only after approval, Clone, unique SOP names, and a new SOP list.

## Read first: what happens to existing data

- **Users stay.** Everyone keeps their account and password.
- **Existing SOPs are deleted** when the new version starts for the first time: they were created
  before the approval workflow. **Download any SOP you want to keep (PDF or Word) before upgrading.**
- The secrets file `.env` is **not** in the zip. The old one must be reused (Step 3); a new one would
  have a different database password and the login server would not start.

---

## Step 1: Stop the old version

Close the two PowerShell windows the app opened (the API and the web app). Keep Docker Desktop running.

**Check:** http://localhost:5173 no longer opens.

## Step 2: Keep the old folder aside

Do **not** unzip over the old folder: files removed in the new version would stay behind and the API
would fail to build. Rename the old folder instead:

```powershell
cd $HOME\Downloads
Rename-Item .\sop-generator sop-generator-old
```

**Check:** `Test-Path .\sop-generator-old\.env` prints `True`.

## Step 3: Unzip the new version and copy the old `.env`

Put the new `sop-generator.zip` in Downloads, then:

```powershell
cd $HOME\Downloads
Expand-Archive .\sop-generator.zip -DestinationPath . -Force
Copy-Item .\sop-generator-old\.env .\sop-generator\.env
cd sop-generator
```

The new folder must be named exactly `sop-generator` (as before): Docker finds the existing users and
data by that name.

**Check:** `Test-Path .\.env` and `Test-Path .\UPGRADE-WINDOWS.md` both print `True`.

## Step 4: Start the new version

```powershell
powershell -ExecutionPolicy Bypass -File .\dev.ps1
```

The first start takes a few minutes (it builds the new code). The API window updates the database on
its own (it logs lines like `Migrating schema "public" to version "8 ..."`). Wait until the API window
shows `SOP Generator ready` and the web app window shows `Local: http://localhost:5173`.

## Step 5: Add the Approver role to the login server (once)

The login server keeps the roles it was first set up with, so the new role has to be added once. Use
the Keycloak admin user from `.env` (`KEYCLOAK_ADMIN_USER` / `KEYCLOAK_ADMIN_PASSWORD`); when they are
not set in `.env`, they are `admin` / `admin-change-me`:

```powershell
$kcUser = 'admin'; $kcPass = 'admin-change-me'   # change if .env sets KEYCLOAK_ADMIN_USER / KEYCLOAK_ADMIN_PASSWORD
docker compose exec keycloak bash -c "/opt/keycloak/bin/kcadm.sh config credentials --server http://localhost:8080 --realm master --user '$kcUser' --password '$kcPass' && /opt/keycloak/bin/kcadm.sh create roles -r sop-generator -s name=sop-approver -s 'description=Reviews and approves submitted SOPs (one user only)'"
```

**Check:** it prints `Created new role with id 'sop-approver'`. If it says the role already exists,
that is fine too.

Do not print the contents of `.env` to read the password; open the file in an editor if needed.

## Step 6: Check that everything works

```powershell
docker compose ps                                                                    # postgres (healthy), keycloak, gotenberg: Up
(Invoke-WebRequest -UseBasicParsing http://localhost:8090/actuator/health).Content  # {"status":"UP"}
```

Then in the browser (http://localhost:5173), sign in as an admin:

1. **My SOPs** opens (empty, because old SOPs were removed).
2. **Users → Add User → Role** shows **Approver**. Add the approver with their **Designation** (for
   example Quality Manager); it is printed on approved SOPs. There can be only one approver.

## Step 7: Clean up (optional, after a few days)

When everything works, the old folder can be deleted:

```powershell
Remove-Item -Recurse -Force $HOME\Downloads\sop-generator-old
```

---

## Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| Keycloak keeps restarting in `docker compose ps` | A new `.env` was created instead of the old one copied | Close the two windows, copy `sop-generator-old\.env` over `sop-generator\.env` (Step 3), start again |
| Users page: adding an Approver fails | Step 5 was skipped | Run Step 5 |
| `create roles` says `Invalid user credentials` | Wrong Keycloak admin user/password | Use `KEYCLOAK_ADMIN_USER` / `KEYCLOAK_ADMIN_PASSWORD` from `.env` |
| API window: compile errors after unzipping | Unzipped over the old folder | Repeat Steps 2–3 with a clean folder |
| Everyone sees an empty SOP list | Expected: old SOPs are removed by this upgrade | Create new SOPs |

## Rules for an AI assistant following this guide

- Do not edit source code, `docker-compose.yml`, `dev.ps1` or `.env` to make things start.
- Do not print, copy anywhere else, or commit the contents of `.env`.
- Never run `docker compose down -v`, `docker volume rm` or `docker system prune`: they delete all users.
- If a step fails and the table does not cover it, stop and show the user the exact error message.
