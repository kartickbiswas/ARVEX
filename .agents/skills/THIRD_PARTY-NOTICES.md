# Third-Party Skills

These skills were copied from audited, license-cleared sources on 2026-12-11. Their upstream
`SKILL.md` files were not edited. A copy of the upstream MIT license is stored as `LICENSE` inside
each installed skill directory.

| Skill ID | Source | Commit | License | Installed files |
| --- | --- | --- | --- | --- |
| `unslop-anything` | [erkamyaman/unslop-anything](https://github.com/erkamyaman/unslop-anything) | `564f7ab2ef6a12a52477b21c5d9d8237817a3850` | MIT | Skill, references, local detector scripts |
| `ui-ux-pro-max` | [nextlevelbuilder/ui-ux-pro-max-skill](https://github.com/nextlevelbuilder/ui-ux-pro-max-skill) | `95b29e8302d486bb41278b3e0d3602637d7e059a` | MIT | Skill, data, references, Python search scripts |
| `brainstorming` | [obra/superpowers](https://github.com/obra/superpowers) | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Superpowers skill and optional local companion |
| `writing-plans` | [obra/superpowers](https://github.com/obra/superpowers) | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Superpowers skill |
| `executing-plans` | [obra/superpowers](https://github.com/obra/superpowers) | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Superpowers skill |
| `subagent-driven-development` | [obra/superpowers](https://github.com/obra/superpowers) | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Superpowers skill and references |
| `dispatching-parallel-agents` | [obra/superpowers](https://github.com/obra/superpowers) | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Superpowers skill |
| `test-driven-development` | [obra/superpowers](https://github.com/obra/superpowers) | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Superpowers skill and testing reference |
| `requesting-code-review` | [obra/superpowers](https://github.com/obra/superpowers) | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Superpowers skill and reviewer prompt |
| `receiving-code-review` | [obra/superpowers](https://github.com/obra/superpowers) | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Superpowers skill |
| `verification-before-completion` | [obra/superpowers](https://github.com/obra/superpowers) | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Superpowers skill |
| `using-git-worktrees` | [obra/superpowers](https://github.com/obra/superpowers) | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Superpowers skill |
| `finishing-a-development-branch` | [obra/superpowers](https://github.com/obra/superpowers) | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Superpowers skill |
| `writing-skills` | [obra/superpowers](https://github.com/obra/superpowers) | `22f0b463e7a5e579904dd6211a520321035526f7` | MIT | Superpowers skill and references |

## Deliberate omissions

- Superpowers `systematic-debugging` was not installed because the project already ships a
  project-authored skill with the same ID. The existing ARVEX skill remains authoritative.
- Superpowers `using-superpowers` and `diagnosing-superpowers` were not installed. They are
  plugin bootstrap and troubleshooting skills, not standalone ARVEX workflow skills.
- `anthropics/skills/frontend-design` was rejected. The repository has no detected repository-level
  license, so the skill cannot be redistributed safely. It is also web-focused, while ARVEX is a
  native Android application.
- The Superpowers plugin, hooks, and install scripts were not installed. Only audited skill
  directories were copied, so no hook runs automatically.

## Verification record

- `ui-ux-pro-max`: 288 stdlib `unittest` tests passed on Python 3.15.2.
- `unslop-anything`: the detector and local scripts were reviewed; the upstream Node test suite
  had environment/upstream failures (Windows symlink permission and a missing upstream docs
  section), which are recorded in the environment report. The detector itself is dependency-free
  and does not use the network.
- All 30 skill directories under `.agents/skills` have unique IDs, valid `name` and
  `description` frontmatter, and no nested `.git` or `node_modules` trees. Every third-party
  skill directory contains its upstream `LICENSE`.
- OpenCode's cached catalogs contain the original 15 project skill IDs; the active session
  catalog contained all 15 newly installed IDs. The active host advertises a 15-entry subset of
  the 30 installed skills, so the workflow document and this index list the exact IDs for explicit
  selection when a skill is not in the current advertised subset. The files remain available; no
  project skill was removed or overwritten.
