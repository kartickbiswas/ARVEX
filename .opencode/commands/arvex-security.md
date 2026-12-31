---
description: Run the ARVEX security and privacy checklist on the requested scope and report evidence-backed findings.
agent: arvex-security-reviewer
subagent: true
---
Perform a read-only security and privacy review of: $ARGUMENTS

If no scope is supplied, review the current project configuration and the current working-tree
security-relevant changes. Read `AGENTS.md`, `Docs/ARVEX-Engineering-Workflow.md`, the relevant
constraints and ADRs (including 0015 and 0016), and load `security-review` and `code-review`.

Check permissions, exported components, intents, package visibility, overlays, screen capture
and foreground services, storage, logging, secrets, dependencies, MCP trust boundaries, and
optional Shizuku/privileged operation boundaries. Confirm production privileged execution stays
disabled unless the current approved task explicitly changed it. Separate enforced OpenCode
permission rules from instruction-only rules and from unverified device behavior.

Report findings in severity order with file/line references, impact, evidence, and minimal
recommended remediation. Do not modify files, execute exploits, run destructive commands, use
browser/device tools, print secrets, or claim a device test that did not run. Shell commands
require approval and should be limited to read-only inspection.
