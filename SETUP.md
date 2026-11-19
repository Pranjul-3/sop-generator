# SOP Generator: setup from scratch

> **Windows, or setting up with an AI assistant?** Follow [SETUP-WINDOWS.md](SETUP-WINDOWS.md): step-by-step,
> with a check after each step and a troubleshooting table.

This guide installs everything on a laptop that has nothing installed yet, then starts the app.
Follow **either** the macOS part **or** the Windows part. Copy each command, paste it into the
terminal, press **Enter**, and wait until it finishes before the next one.

- Time: about 30–45 minutes the first time (mostly downloads). Later starts take about a minute.
- The AI uses **your own Claude Code login**. No API keys are needed.
- Internet is needed for the installs and while the app runs.

What gets installed: **Java 21**, **Node.js** (includes npm), **Docker Desktop**, **VS Code**,
**Claude Code** (and **Git** on Windows). Maven is not needed; the project downloads it itself.

---

## How to open a terminal

| | |
|---|---|
| **macOS** | Press `Cmd + Space`, type **Terminal**, press Enter. |
| **Windows** | Click Start, type **PowerShell**, right-click **Windows PowerShell** → **Run as administrator** (needed for the installs). |
| **Inside VS Code** (after it is installed) | Menu **Terminal → New Terminal**, or press ``Ctrl + ` `` |

When a step says *"close and reopen the terminal"*, do exactly that: newly installed commands are
only found in a new terminal window.

---

## macOS

### 1. Install Homebrew (the macOS package installer)

```bash
/bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"
```
It asks for your **Mac login password** (nothing shows while you type; that is normal) and may
install the *Command Line Tools*: accept and wait.

When it finishes it prints *"Next steps"*. On Apple Silicon Macs (M1/M2/M3/M4) run these three lines:
```bash
echo >> ~/.zprofile
echo 'eval "$(/opt/homebrew/bin/brew shellenv)"' >> ~/.zprofile
eval "$(/opt/homebrew/bin/brew shellenv)"
```
Check: `brew --version` prints a version number.

### 2. Install Java, Node.js, Docker and VS Code

```bash
brew install --cask temurin@21
brew install node
brew install --cask docker-desktop
brew install --cask visual-studio-code
```
If `docker-desktop` is not found, use `brew install --cask docker` instead (older Homebrew name).

### 3. Start Docker Desktop once

```bash
open -a Docker
```
Accept the licence, skip the sign-in, and wait until the whale icon in the top menu bar says
**Docker Desktop is running**. Docker must be running every time you use the app.

### 4. Install Claude Code and sign in

```bash
curl -fsSL https://claude.ai/install.sh | bash
```
**Close and reopen the terminal**, then:
```bash
claude
```
Type `/login`, press Enter, and sign in with your Claude account in the browser. Then type `/exit`.

### 5. Check everything

```bash
java -version
node -v
npm -v
docker info
claude -p "Reply with the word OK"
```
Expected: Java **21**, Node **v22 or higher**, npm a version number, `docker info` without an
error, and Claude prints **OK**.

### 6. Unzip and start the app

Put `sop-generator.zip` in your **Downloads** folder, then:
```bash
cd ~/Downloads
unzip sop-generator.zip
cd sop-generator
chmod +x dev.sh backend/mvnw
./dev.sh
```
The first start takes several minutes (it downloads packages and builds). It is ready when you see
`Local: http://localhost:5173`. Open **http://localhost:5173** in your browser.

To work in VS Code: open VS Code → **File → Open Folder…** → choose `Downloads/sop-generator`.
Next time you can start the app from VS Code's terminal with `./dev.sh`.

---

## Windows (10 or 11)

Use **PowerShell as administrator** for steps 1–3 (see *How to open a terminal*).

### 1. Turn on WSL (Docker needs it), then restart

```powershell
wsl --install
```
**Restart the computer** when it finishes. If it says WSL is already installed, continue.

### 2. Install Java, Node.js, Git, Docker and VS Code

Open **PowerShell as administrator** again and run one line at a time:
```powershell
winget install -e --id EclipseAdoptium.Temurin.21.JDK --accept-package-agreements --accept-source-agreements
winget install -e --id OpenJS.NodeJS.LTS
winget install -e --id Git.Git
winget install -e --id Docker.DockerDesktop
winget install -e --id Microsoft.VisualStudioCode
```
If `winget` is not recognised, install **App Installer** from the Microsoft Store, then try again.

**Restart the computer** after these installs (Docker needs it).

### 3. Start Docker Desktop once

Open **Docker Desktop** from the Start menu. Accept the licence, skip the sign-in, and wait until
it says **Engine running** (bottom left). Docker must be running every time you use the app.

### 4. Install Claude Code and sign in

Open a **normal** PowerShell (not administrator):
```powershell
irm https://claude.ai/install.ps1 | iex
```
**Close and reopen PowerShell**, then:
```powershell
claude
```
Type `/login`, press Enter, and sign in with your Claude account in the browser. Then type `/exit`.

### 5. Check everything

```powershell
java -version
node -v
npm -v
docker info
claude -p "Reply with the word OK"
```
Expected: Java **21**, Node **v22 or higher**, npm a version number, `docker info` without an
error, and Claude prints **OK**.

If `npm` says *"running scripts is disabled on this system"*, run this once and try again:
```powershell
Set-ExecutionPolicy -Scope CurrentUser -ExecutionPolicy RemoteSigned
```

### 6. Unzip and start the app

Put `sop-generator.zip` in your **Downloads** folder, then in a normal PowerShell:
```powershell
cd $HOME\Downloads
Expand-Archive .\sop-generator.zip -DestinationPath .
cd sop-generator
powershell -ExecutionPolicy Bypass -File .\dev.ps1
```
It opens **two extra windows** (the API and the web app). Keep them open. The first start takes
several minutes. When the web app window shows `Local: http://localhost:5173`, open
**http://localhost:5173** in your browser.

To work in VS Code: open VS Code → **File → Open Folder…** → choose `Downloads\sop-generator`.
Next time you can start the app from VS Code's terminal with the same `powershell … dev.ps1` command.

---

## First sign-in (both)

| | |
|---|---|
| Email | `admin@example.com` |
| Temporary password | `ChangeMe-12345!` |

You will be asked to choose your own password: 10–64 characters, with a capital letter, a
lowercase letter, a number and a special character.

Then:
1. Open **Users** (tab at the top of the page) → **Add User**: your real email, role **Admin**.
   Add the **Approver** the same way (role Approver, with their designation).
2. Click **Copy Details** to copy your sign-in details.
3. Sign out (top right), sign in as yourself, and delete `admin@example.com`.

To give someone else access, add them on the same page. If they lose their temporary password,
use **Login Details** on their row (or **Reset Password** there).

---

## Using it

1. **Task**: describe what the SOP should cover, or click **Use an Example**.
2. **SOP Details**: SOP Number, Client Name and SOP Name are required. The ✨ button in SOP Name
   suggests a name from the task; the check button confirms the name is not used by another of
   your SOPs. **Generate SOP** stays disabled until everything required is filled and the name is checked.
3. Click **Generate SOP**. It takes about 30–60 seconds; progress shows on the right.
4. Review and edit the sections. Changes save automatically ("All changes saved" at the top).
5. Click **Submit for Approval**. The approver approves it (their name, designation and the date
   are printed in the SOP) or rejects it with a reason; then edit it and submit again.
6. Once approved: **Download PDF** or **Download DOCX** (company template). To change an approved
   SOP, use **Clone** (a new draft with a new name).
7. Find every SOP again under **My SOPs**: search, open, or delete.

**Approver:** an admin adds one user with the role **Approver** (with a designation, for example
Quality Manager) on the Users page. There can be only one. The approver cannot create SOPs; they see
the submitted SOPs and approve or reject them.

Avoid typing confidential client details into the task box.

---

## Stop and start again

| | macOS | Windows |
|---|---|---|
| Stop | `Ctrl + C` in the terminal | Close the two extra windows |
| Stop Docker services too | `docker compose down` | `docker compose down` |
| Start again | `cd ~/Downloads/sop-generator` then `./dev.sh` | `cd $HOME\Downloads\sop-generator` then `powershell -ExecutionPolicy Bypass -File .\dev.ps1` |

Remember to open **Docker Desktop** first.

---

## Troubleshooting

| Problem | Fix |
|---|---|
| `command not found` / `not recognized` right after installing | Close and reopen the terminal (Windows: or restart the computer) |
| "Docker is not running" / "Cannot connect to the Docker daemon" | Open Docker Desktop and wait until it says running |
| "Port … already in use" | Another program uses 3000, 5173, 8090 or 8180. Close it, or restart the computer. |
| Sign-in page doesn't open / "Sign-in failed" | Wait 30 seconds (the login server is starting) and refresh |
| "Invalid username or password" with a temporary password | Copy it again from **Users → Login Details** (no extra spaces) |
| "Cannot reach the server" message in the app | Look at the API window/terminal for the error. Check `java -version` shows 21. |
| "The AI provider failed…" | Run `claude -p "Reply with the word OK"`. If it fails, run `claude` and `/login` again. |
| PDF download fails | Docker is not running, or run `docker compose up -d` |
| Windows: "running scripts is disabled" | Use the exact `powershell -ExecutionPolicy Bypass -File .\dev.ps1` command |
| Windows: Docker says WSL is missing or outdated | Run `wsl --update` in PowerShell as administrator, then restart |

**Logs:** the backend writes to `backend/logs/sop-generator.log` (errors only:
`sop-generator-error.log`). Error messages in the app show a **Ref** code; search for it in the log
to see what happened.

Company laptop: if installing Docker or Claude Code is blocked, ask IT, or use a personal laptop.
