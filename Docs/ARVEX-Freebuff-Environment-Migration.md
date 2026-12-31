# ARVEX — Freebuff Environment Migration

**Status:** Historical migration record. Freebuff is no longer the primary development agent;
OpenCode 2.6.7 was restored on 2026-12-27. See
[`superpowers/specs/2026-12-27-opencode-migration-and-development-environment.md`](superpowers/specs/2026-12-27-opencode-migration-and-development-environment.md).
Configuration only. No application code, resource, Gradle, manifest, architecture, or navigation
change was made.
**Date:** 2026-12-11
**Source environment:** OpenCode (`opencode.json`, schema `https://opencode.ai/config.json`).
**Target environment:** Freebuff Desktop 0.0.211.

## 1. What stayed the same

- `opencode.json` is kept unchanged as the migration source. Nothing was deleted.
- All 30 skill directories under `.agents/skills/` are kept unchanged: original IDs, `SKILL.md`
  content, supporting files, and third-party `LICENSE` files.
- ARVEX rules are unchanged: `AGENTS.md`, `.pi/APPEND_SYSTEM.md`,
  `Docs/ARVEX-Engineering-Workflow.md`, `Docs/ARVEX-Architecture.md`,
  `Docs/ARVEX-Design-System.md`, and ADR 0002–0008.
- `Android/` was not modified.

## 2. Skills

Freebuff reads project skills from `.agents/skills/` (`.claude/skills`,
`.agents/skills`, `.freebuff/skills` are all accepted paths). The existing directory is used
as is; no skill was copied, rewritten, merged, or renamed.

Inventory at migration time:

| Class | Count | Notes |
| --- | ---: | --- |
| Project-authored | 16 | Includes `documentation` |
| Third-party (MIT, license file in each directory) | 14 | Superpowers workflow skills, `ui-ux-pro-max`, `unslop-anything` |
| Total directories | 30 | Every directory has `SKILL.md` with `name` and `description` |

Third-party provenance, commits, and licenses are recorded in
`.agents/skills/THIRD_PARTY-NOTICES.md`. All 14 third-party directories contain `LICENSE`.

Freebuff advertises a subset of skills in each session's catalog. This session advertised 7
project skills. The other 23 are on disk and load by explicit path; they are not deleted and
not incompatible.

Contextual activation stays as written in `Docs/ARVEX-Engineering-Workflow.md` §3. Do not load
every skill into every task.

## 3. MCP servers

**Config file:** `.agents/mcp.json` (Freebuff CLI project scope, documented format
`{"mcpServers": {...}}`).

Freebuff Desktop reads `~/.agents/mcp.json` and `~/.freebuff/mcp.json`, and adds servers
through **Integrations → Custom**. It does not read the project `.agents/mcp.json`. To use
these six servers in Desktop, add them there; Desktop writes them to `~/.agents/mcp.json`.

| Server | Transport | Source value kept | Authentication |
| --- | --- | --- | --- |
| `context7` | Streamable HTTP | `https://mcp.context7.com/mcp` | None |
| `deepwiki` | Streamable HTTP | `https://mcp.deepwiki.com/mcp` | None |
| `github` | Streamable HTTP | `https://api.githubcopilot.com/mcp/readonly` + `X-MCP-Toolsets` | Bearer token required (401 without it) |
| `figma` | Streamable HTTP | `https://mcp.figma.com/mcp` | Sign-in required (401 without it) |
| `mobile-mcp` | stdio | `npx -y @mobilenext/mobile-mcp@1.0.21` | None; needs `adb` and a device |
| `playwright` | stdio | `npx -y @playwright/mcp@0.0.87 --headless --isolated …` | None |

Adaptations, all forced by the Freebuff schema (`z.strictObject`):

- OpenCode `environment` → Freebuff `env`.
- OpenCode `type: "remote"` → Freebuff `type: "http"`.
- OpenCode `cwd` and `timeout` removed. Freebuff rejects unknown keys and has no per-server
  `cwd` or `timeout` field. Servers start in the session working directory.
- Remote servers get `type: "http"`; stdio servers get `type: "stdio"`.
- No secret is written to the file. `$VAR` in `env` is resolved from the process environment,
  but Freebuff does not resolve variables in `headers`, so no token placeholder is used for
  GitHub or Figma.

## 4. Integrations and plugins

- OpenCode plugins: none configured.
- Supported natively by Freebuff: MCP servers, project instructions, project skills, and the
  GitHub app integration (separate from the GitHub MCP server).
- Not migrated: no OpenCode-specific plugin, hook, or permission file has a Freebuff
  equivalent. Freebuff hooks are not supported in this environment, so no workflow may depend
  on a file-change hook. Put checks in the Gradle command instead.
- No OAuth credential or bearer token was copied.

## 5. Security restrictions

Preserved:

- No unsafe browser code execution: do not enable the Playwright `browser_run_code_unsafe`
  tool. In Desktop, open the server's connector and choose only the tools the agent may use,
  or use **Safe only**. The OpenCode `permissions` deny entry has no Freebuff file equivalent.
- Local servers stay headless and isolated; Playwright uses `--isolated` and
  `--block-service-workers`.
- Telemetry stays off for `mobile-mcp` (`MOBILEMCP_DISABLE_TELEMETRY=1`, `DO_NOT_TRACK=1`).
- No token, key, password, or OAuth credential is in the repository.
- No new network action beyond the connection tests in §6.
- No destructive command, no Git initialization.

## 6. Verification record

- 30 skill directories, unique IDs, valid frontmatter; 14 third-party `LICENSE` files present.
- `.agents/mcp.json` parses as JSON and matches the documented Freebuff schema.
- MCP `initialize` request over HTTP:
  - `context7` → HTTP 200, server info returned.
  - `deepwiki` → HTTP 200, server info returned.
  - `github` → HTTP 401, `missing required Authorization header`.
  - `figma` → HTTP 401, Unauthorized.
- `mobile-mcp` and `playwright` were not started: they need an `npx` download and the user's
  approval, and there is no MCP tool in this session to call them.
- MCP tools are not exposed in this session, so no server is "connected" here. Configuration
  is not connectivity.
- `AGENTS.md` content is present in this session's instructions, so project instructions are
  active for this session.

## 7. Manual steps for the owner

1. Desktop: **Integrations → Custom** (not Settings). Add each server from
   `.agents/mcp.json`. Use the same name, URL or command, and args.
2. Approve each server, then choose its tools. Leave out Playwright's unsafe code tool.
3. GitHub: add the bearer token in the connector, or set it outside the repository. Do not
   paste it into `mcp.json`.
4. Figma: complete the Figma sign-in. If Freebuff cannot complete Figma OAuth, use the Figma
   desktop app workflow instead; the server stays unconnected here.
5. Attach the Android device, then start `mobile-mcp` and allow device tools.
6. Keep project instructions enabled for this project in Desktop settings.
