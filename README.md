# SOP Generator

Generates Standard Operating Procedures from Microsoft Learn content and exports them as
**DOCX** and **PDF** in the SOP Word template.

```
Context ──► Microsoft Learn (MCP) ──► AI provider ──► SOP JSON ──► edit in browser ──► DOCX / PDF
```

| Part | Tech | Port |
|---|---|---|
| `backend/` | Java 17+, Spring Boot 3.5, springdoc (Swagger), Apache POI, Caffeine | 8090 |
| `frontend/` | React 19, TypeScript (strict), Vite, lucide-react | 5173 |
| `docker/gotenberg` | Gotenberg 8 (LibreOffice) + Calibri-compatible fonts, DOCX → PDF | 3000 |
| `docker/keycloak` | Keycloak 26, the login server (realm `sop-generator`) | 8180 |

---

## Prerequisites

- **JDK 17+** (21 recommended). Maven is not needed: the project's Maven Wrapper (`mvnw`) downloads it.
- **Node 22+** (includes npm)
- **Docker** (Docker Desktop or Colima) for the login server (Keycloak) and PDF export (Gotenberg)
- **Claude Code** signed in with your Claude subscription. The local AI provider uses it.

## Run (development)

```bash
./dev.sh
```

This starts Gotenberg, the API and the web app. Then open:

- Web app: http://localhost:5173 (sign in first, see **Login** below)
- Swagger UI: http://localhost:8090/swagger-ui.html (click **Authorize** to sign in)
- Keycloak admin console: http://localhost:8180
- Health: http://localhost:8090/actuator/health

To run the parts separately:

```bash
docker compose up -d --build                    # PDF converter
cd backend  && mvn spring-boot:run              # API (set CLAUDE_CLI_PATH if `claude` is not on PATH)
cd frontend && npm install && npm run dev       # Web app
```

## Tests and checks

```bash
cd backend  && mvn test             # parser, scanner and DOCX rendering against the real template
cd frontend && npm run typecheck    # strict TypeScript
```

---

## AI provider: free now, company key later

The backend talks to AI only through the `AiProvider` interface. The `AI_PROVIDER` setting
chooses the implementation, so switching never needs code changes:

| `AI_PROVIDER` | Class | Cost | Use |
|---|---|---|---|
| `claude-cli` (default) | `ClaudeCliProvider` | your Claude subscription | **You, locally only.** Do not let other people use it. |
| `openai-compatible` | `OpenAiCompatibleProvider` | **free tiers** | Google Gemini (free tier), Ollama (local), Groq, GitHub Models |
| `anthropic-api` | `AnthropicApiProvider` | pay per use | Production, once the company provides a key |

Copy `.env.example` to `.env` and uncomment one option. `./dev.sh` loads it automatically.

**Free Google Gemini (recommended free option):**
1. Sign in at https://aistudio.google.com/apikey and click **Create API key**. No card is needed.
2. In `.env`, set `AI_PROVIDER=openai-compatible` and `OPENAI_COMPAT_API_KEY=<key>`.
3. Run `./dev.sh`.

Free-tier notes:
- Google may use free-tier prompts to improve its products. The source text is public
  Microsoft Learn content. **Don't type confidential client details into the context field.**
- Free tiers have per-minute limits. If you hit one, the app shows "usage limit reached";
  wait a minute and try again.
- The default model `gemini-flash-latest` always points to Google's current Flash model. To pin
  a specific version, set `OPENAI_COMPAT_MODEL`.

**When the company provides an Anthropic key:**
```bash
AI_PROVIDER=anthropic-api
ANTHROPIC_API_KEY=sk-ant-...
```

## Login

Keycloak handles sign-in. **There is no sign-up page**: only users an admin adds can sign in, so
the user list is the allow-list. Any email works, company or personal. **The email is the username.**

Opening the app goes straight to the branded login page (theme `docker/keycloak/themes/sop`: logo,
brand colours, and an "Access is by invitation only" note with a tooltip for external users).

**Password rules** (enforced by Keycloak, including at first sign-in): 10–64 characters, at least
one uppercase letter, one lowercase letter, one number and one special character, and not the
same as the email.

| Role | Can |
|---|---|
| `sop-author` | Generate, edit and export SOPs |
| `sop-admin` | Same as author, plus the **Users** page (add and remove people) |

A signed-in user **without** one of these roles sees a "No access yet" screen, and the API
returns 403.

**First sign-in (seeded admin):** email `admin@example.com`, temporary password `ChangeMe-12345!`
(`ChangeMe-12345` on installs created before 05-Nov-2026). Keycloak asks for a new password
immediately. Then add yourself as an admin with your real email and delete the seeded account.

**Add or remove team members:** in the app, open the **Users** tab (admins only).
- **Add user:** enter email, first name and last name, and tick *Admin* if they should manage users
  too. The app shows a temporary password once. Click **Copy details** and send them to the
  person. They choose their own password at first sign-in.
- **Delete:** click **Delete**, then **Confirm delete**. You cannot delete yourself.
- Emails outside `malomatia.com` show an **External** badge (set `INTERNAL_EMAIL_DOMAIN` to change it).
- "Not signed in yet" means they haven't set their own password yet.

The backend manages accounts through its own Keycloak service account (`sop-api-admin`, secret
`KEYCLOAK_ADMIN_CLIENT_SECRET` in `.env`). You don't need the Keycloak admin console for daily use.

After a user is deleted, their current session stops working within 15 minutes, and they can't sign in again.

**How it works:** the web app signs in with OpenID Connect (authorization code + PKCE) and sends
the access token on every API call. Spring Security checks the signature, issuer, audience
(`sop-api`) and role. Generation and exports are logged with the user's email.

**Moving to Microsoft Entra ID later** is a settings change only:
`AUTH_ISSUER_URI=https://login.microsoftonline.com/<tenant>/v2.0`, `AUTH_AUDIENCE=<api app id>`,
`AUTH_ROLES_CLAIM=roles`, and in the frontend `VITE_AUTH_AUTHORITY` and `VITE_AUTH_CLIENT_ID`.

## Configuration (environment variables)

| Variable | Default | Purpose |
|---|---|---|
| `SERVER_PORT` | `8090` | API port |
| `AI_PROVIDER` | `claude-cli` | `claude-cli` or `anthropic-api` |
| `AI_TIMEOUT` | `PT5M` | Maximum time for one generation |
| `CLAUDE_CLI_PATH` | `claude` | Path to the Claude Code binary |
| `CLAUDE_CLI_MODEL` | `sonnet` | Model alias for the CLI |
| `ANTHROPIC_API_KEY` | (none) | Required for `anthropic-api` |
| `ANTHROPIC_MODEL` | `claude-sonnet-5-5` | API model |
| `OPENAI_COMPAT_BASE_URL` | Gemini OpenAI endpoint | Free/OpenAI-compatible service URL |
| `OPENAI_COMPAT_API_KEY` | (none) | Key for that service (empty for Ollama) |
| `OPENAI_COMPAT_MODEL` | `gemini-flash-latest` | Model name on that service |
| `OPENAI_COMPAT_JSON_MODE` | `true` | Ask the service for JSON output (turn off if unsupported) |
| `LEARN_MAX_SOURCES` | `4` | Learn pages per SOP (lower for small free limits) |
| `LEARN_MAX_CHARS_PER_SOURCE` | `40000` | Characters kept per page |
| `LEARN_MCP_URL` | `https://learn.microsoft.com/api/mcp` | Microsoft Learn MCP server (public, no key) |
| `GOTENBERG_URL` | `http://localhost:3000` | PDF converter |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Allowed browser origins |
| `AUTH_ENABLED` | `true` | Require login for `/api` |
| `AUTH_ISSUER_URI` | Keycloak realm URL | Login server that issues tokens |
| `AUTH_AUDIENCE` | `sop-api` | Required token audience |
| `AUTH_ROLES_CLAIM` | `realm_access.roles` | Where roles are in the token |
| `AUTH_ALLOWED_ROLES` | `sop-author,sop-admin` | Roles allowed to use the API |
| `KEYCLOAK_ADMIN_PASSWORD` | `admin-change-me` | Keycloak admin password on first start |
| `KEYCLOAK_ADMIN_CLIENT_SECRET` | (required) | Backend's Keycloak service-account secret (Users page) |
| `INTERNAL_EMAIL_DOMAIN` | `malomatia.com` | Emails outside it are marked External |

Other settings, such as the number of sources, the content limits, the excluded URL types and the standard references for section 16, are in `backend/src/main/resources/application.yml`.

---

## Share it with a link (Cloudflare quick tunnel)

`share.sh` gives the running app a temporary public HTTPS link, so someone else can use it from
their own browser. macOS; needs `brew install cloudflared`.

```bash
./dev.sh          # terminal 1: start the app
./share.sh        # terminal 2: prints https://<random-words>.trycloudflare.com
```

- Add the person on the **Users** page first; only invited users can sign in.
- The link works while `./dev.sh`, `./share.sh` and the laptop are running. It changes on every start.
- Press Ctrl+C in terminal 2 to stop sharing; the link is removed from Keycloak again.
- How it works: the Vite dev server serves the app, the API (`/api`) and Keycloak (`/realms`,
  `/resources`) from one address, and the tunnel exposes that address. Keycloak names its issuer
  after the visitor's address, so the backend accepts this realm from any host and trusts tokens
  by their signature (keys fetched from the local Keycloak; see `JwtDecoderConfig`).
- `share.sh` signs in to the Keycloak admin console (`KEYCLOAK_ADMIN_USER` / `KEYCLOAK_ADMIN_PASSWORD`
  in `.env`, default `admin` / `admin-change-me`) to allow the link as a sign-in redirect.
- AI requests from the link use this laptop's AI provider (Claude Code login or API key).

## Database (saved SOPs)

Every generated SOP is saved as a draft in **PostgreSQL** (Docker service `postgres`), and edits on
the review page are saved automatically. Users see their own SOPs under **My SOPs**; admins can
switch to **Everyone**.

- Started by `./dev.sh` / `dev.ps1` with the other Docker services. Data is kept in the
  `postgres-data` volume (`docker compose down -v` deletes it).
- Tables are created and upgraded by **Flyway** on backend startup
  (`backend/src/main/resources/db/migration`). Never edit an applied migration; add `V2__…sql`.
- Settings in `.env`: `DB_PORT` (default **5442**, host-only), `DB_NAME`, `DB_USER`, `DB_PASSWORD`.
- Browse it with any PostgreSQL client (DBeaver, pgAdmin, TablePlus) at `localhost:5442`, or:
  `docker compose exec postgres psql -U sopgen -d sopgen -c "select sop_number, sop_name, owner_email, updated_at from saved_sop"`
- API: `GET /api/v1/sops` (search, page, size, everyone), `GET/PUT/DELETE /api/v1/sops/{id}`.
  `PUT` takes the version you loaded; an older version returns 409 (edited elsewhere).

Keycloak uses its **own database** (`keycloak`, login `keycloak`, password `KC_DB_PASSWORD` in
`.env`) in the same PostgreSQL. It is created by `docker/postgres/init/01-keycloak-database.sh`
the first time the `postgres-data` volume is created; the start scripts add `KC_DB_PASSWORD` to
`.env` automatically. Keycloak creates and upgrades its own tables there.

## Logs and debugging

The backend logs to the console and to daily files in `backend/logs/`:

| File | Contents |
|---|---|
| `sop-generator.log` | Everything at `LOG_LEVEL` (default `INFO`) |
| `sop-generator-error.log` | Warnings and errors only |

Older days are gzipped (`sop-generator-2026-11-05.0.log.gz`) and deleted after `LOG_MAX_DAYS` (14).
A file also rolls over at 20 MB.

Every line carries a **request ID** and the **signed-in user**:

```
2026-11-05 10:42:13.512 INFO  [3f9c1a2b7d4e] [admin@example.com] [http-nio-8090-exec-3] c.s.users.UserAdminService - User 51c3e5ac-… deleted by admin@example.com
2026-11-05 10:42:13.514 INFO  [3f9c1a2b7d4e] [admin@example.com] [http-nio-8090-exec-3] c.s.logging.RequestLoggingFilter - DELETE /api/v1/admin/users/51c3e5ac-… -> 204 in 41 ms
```

Each request ends with one summary line (method, path, status, time). The ID is returned in the
`X-Request-Id` response header and in error bodies (`requestId`). Server errors in the app show it
in the toast, e.g. "The document could not be created. (Ref: 3f9c1a2b7d4e)". To see what happened:

```bash
grep 3f9c1a2b7d4e backend/logs/sop-generator*.log      # one request, start to finish
tail -f backend/logs/sop-generator-error.log           # watch only problems
```

Passwords, tokens and SOP content are never logged. Set `LOG_LEVEL=DEBUG` in `.env` for more detail.

## API

| Method | Path | Body | Returns |
|---|---|---|---|
| `POST` | `/api/v1/sop/generate` | `{ context, metadata, sourceUrls? }` | `{ document, sources, warnings }` |
| `POST` | `/api/v1/sop/suggest-name` | `{ context }` | `{ name }` (AI-suggested SOP title) |
| `POST` | `/api/v1/sop/export/docx` | `SopDocument` | `.docx` file |
| `POST` | `/api/v1/sop/export/pdf` | `SopDocument` | `.pdf` file |
| `GET` | `/api/v1/learn/search?q=` | | Microsoft Learn results |

Errors use RFC 7807 `ProblemDetail` with a stable `code` field (see `ErrorCode`).

## Backend structure

```
com.sopgenerator
├── api/          controllers (HTTP only), DTOs, GlobalExceptionHandler
├── security/     SecurityConfig (JWT resource server), TokenRolesConverter, CurrentUser
├── users/        Users page: UserAdminService, UserDirectory → KeycloakUserDirectory
├── config/       typed @ConfigurationProperties, CORS, OpenAPI, HTTP client factory
├── domain/       SopDocument, SopMetadata, SopContent (records)
├── learn/        McpHttpClient (JSON-RPC over HTTP), McpLearnClient (cached), LearnSourceService
├── ai/           AiProvider + providers/, SopPromptBuilder, SopDraftParser
│                 (system prompt: resources/prompts/sop-system-prompt.md)
├── safety/       SensitiveDataScanner (IPs, emails, secrets, UNC paths → warnings)
├── sop/          SopGenerationService (orchestration), SopMetadataFactory
└── export/       SopExportService, PdfConverter → GotenbergPdfConverter
    └── docx/     SopDocxRenderer = MetadataWriter + BodyWriter + TableOfContentsWriter
```

### How the DOCX is produced
The real template (`resources/templates/sop-template.docx`) is opened with Apache POI:

1. **MetadataWriter** fills the cover, the Document Version table, the Revision History table and
   the footers (revision, date, classification, copyright year). It also removes the yellow
   placeholder highlighting. Text is matched across Word "runs" and inside footer text boxes.
2. **BodyWriter** replaces the guidance text from "Purpose" up to "End of Document" with the
   generated sections. It copies the template's own heading and bullet paragraph formatting, so
   numbering, colours and fonts match. The guidance-only "Writing Style" section is left out.
3. **TableOfContentsWriter** removes "Writing Style" from the table of contents, renumbers the
   entries, and tells Word to refresh page numbers on open. Gotenberg refreshes them for the PDF.

The PDF is always converted from that DOCX, so both files are identical.

---

## Frontend design and UI kit

The design uses one set of design tokens with the malomatia brand colour. Tokens live in `frontend/src/styles/tokens.css`; change the four
`--brand*` values to re-theme everything.
The Keycloak login theme (`docker/keycloak/themes/sop/login/resources/css/sop.css`) uses the same values.

**Typography:** Material Design 3 type scale (headline, title, body, label tokens in `tokens.css`,
e.g. `font: var(--type-title-medium)`), set in **Inter**, bundled with the app (`@fontsource-variable/inter`)
and the login theme (`fonts/`), so no external font requests. Page titles use headline-small, section
titles title-medium, and side-panel and table headers uppercase label-small.

**Review page:** the editor and an always-visible **inspector** (tabs: Outline with scroll-spy, Sources, Checks) scroll independently, and the sidebar auto-collapses to icons (`AppShell autoCollapseSidebar`).

**Layout** (`src/app/AppShell.tsx`): fixed app bar (logo, product name, user menu), collapsible
sidebar (drawer on mobile), breadcrumbs, and a bordered content box. Each page is a `.page` with
a `TitleBar`, a scrolling body and a sticky footer for actions.

**Components** (`src/shared/ui`, import from `shared/ui`):

| Area | Component | Key props / use |
|---|---|---|
| Buttons | `Button` | `variant`: primary, secondary, outline, ghost, danger, link · `size`: xs–lg · `icon`, `loading`, `loadingText`, `fullWidth` |
| | `IconButton` | `icon`, `label` (accessible name), `variant`, `loading`, `showTooltip` |
| | `CopyButton` | `text`, `label`, `successMessage` (copy + toast + check icon) |
| Form | `TextInput` / `TextArea` | Outlined. `labelPosition`: **border** (default), top, hidden · `tooltip` (ⓘ inside) · `hint`, `error`, `leadingIcon`, `maxLength` + `showCount`; TextInput `type="password"` adds show/hide; TextInput **`action`** (icon button inside the field with a hover tooltip, e.g. ✨ suggest an SOP name) · TextInput **`allow`**: digits, version, personName, text (blocks other characters as you type or paste); `maxLength` is enforced the same way. Both explain what was blocked in a toast |
| | `Select` | Same field look and props as TextInput; typed `options` (`label`, `description`, `icon`), `onChange(value)`; options open in the shared `OptionList` (custom, not the browser's list) |
| | `LinesField`, `Checkbox`, `SearchInput`, `PasswordRules` | Helpers (`PasswordRules` follows `password.config.ts`) |
| Layout | `Page` (+ `PageFooter`, `TwoColumn`) | Page with header, scrolling body and sticky footer; `onSubmit` makes it a form; `bodyScroll={false}` for side-by-side panes that scroll independently |
| | `TitleBar` (`title`, `subtitle`, `tooltip` = ⓘ next to the title, `onBack`, `actions`), `Breadcrumbs`, `Accordion` (+ `useAccordion`, `revealAccordion`) | Headers and collapsible sections; `hint` shows muted text after the title (e.g. "Optional"); the ⓘ never toggles the section |
| | `ChipGroup` | Wrapping row of chips with an optional lead-in label |
| | `Panel` | Bordered box with title, `icon`, `aside`, `tone`: default, warning, success |
| Navigation | `SegmentedControl` | Pill tabs with optional icon and badge, arrow-key support (used by the Review inspector) |
| | `EmptyState`, `StatusScreen` | Empty lists; full-screen loading / no access / error |
| Data | `DataTable` | Typed `columns` (`render`, `align`, `hideOnMobile`), loading rows, empty state |
| | `KeyValueList` | Label/value pairs (`emphasis` for codes/passwords) |
| Feedback | `Chip` | One chip, two variants: `variant="status"` (default; `tone`: neutral, brand, success, warning, danger, info; optional `tooltip`) and `variant="suggestion"` (clickable, `selected`) |
| | `Tooltip` (+ `useTooltip`), `InfoTip`, `Spinner`, `Stepper` | Tooltip: hover/focus, click to pin; `placement` top/bottom/left/right, `compact`, `enabled`. `Stepper`: `variant` numbered or progress, per-step `icon`, `connector` timeline line |
| Overlays | `Modal`, `ConfirmDialog`, `useConfirm()`, `DropdownMenu` (actions; `pinToViewportEdge` for corner menus) |
| | `OptionList` + `usePopover` + `useListNavigation` | Shared base of `DropdownMenu` and `Select`: one card style (icon, label, description, ✓ selected), positioning that's never clipped, and keyboard support (arrows, Home/End, Enter, Esc, type to jump) | `await confirm({ title, message, tone })` anywhere (needs `ConfirmProvider`) |
| Display | `Avatar`, `Logo`, `ProfileCard` | `ProfileCard`: email and details, with avatar and name (`identity`: always, or mobile only when the app bar already shows them) |

**Hooks** (`src/shared/hooks`): `useDisclosure` (open/close/toggle), `useOutsideClick`, `useEscapeKey`, `useClipboard`, `useFloatingPosition` (places tooltips and menus next to their trigger on any side, flips at the window edge, follows size changes), `useMediaQuery`, `useScrollSpy` (highlights the section in view; follows whichever container scrolls).
**Utilities** (`src/shared/lib`): `validators` (`isBlank`, `isEmail`, `isExternalEmail`), `user.fullName`.

**Input rules** (`shared/lib/inputRules.ts`) match the backend patterns in `common/InputPatterns.java`: SOP number digits only; issue digits and dots; person names letters, spaces, apostrophes, hyphens and dots; other text without symbols such as `@ # $ % < >`.

**Errors:** every error message is a toast (repeats refresh the visible toast instead of stacking). Invalid fields turn red, and their error text is kept for screen readers only.

**Text style:** labels, headings, buttons and tabs use Title Case ("SOP Name", "Add User"); sentences (hints, tooltips, messages) use sentence case.

Rules: all user-facing text in `shared/config/constants.ts`, numbers and settings in
`shared/config/*.config.ts`, icons from `lucide-react`, strict TypeScript with no `any`.

## Not in phase 1 (planned)

- PostgreSQL for saved SOPs, versions and an audit log.
- Rate limiting on `/generate`.
- Picking sources in the UI (the API already accepts `sourceUrls`).
- Removing the "DRAFT" watermark once an SOP is approved.
