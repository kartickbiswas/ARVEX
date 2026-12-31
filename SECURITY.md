# Security Policy

ARVEX is under active development and is not described as production-ready or publicly released.
Use this policy for vulnerabilities affecting ARVEX source, Android application behavior,
permissions, local data handling, or security-sensitive integrations.

## Reporting a vulnerability

The intended reporting mechanism is GitHub private vulnerability reporting. It becomes available
after the repository owner enables private vulnerability reporting for the public repository.
This mechanism is not claimed to be enabled yet.

Until it is enabled, do not publish sensitive vulnerability details in a public issue. Use a
responsible disclosure process that allows maintainers to investigate and coordinate a fix before
technical details are made public.

Please include only enough information to reproduce the issue:

- ARVEX version or commit
- Android version and device or emulator type
- Reproduction steps in a test or development environment
- Observed impact
- Relevant logs with secrets, credentials, tokens, and personal information removed
- Any permission or configuration required to reproduce the issue

Do not test credentials, access accounts or devices you do not own, modify user data, or attempt
privilege escalation outside an explicitly authorized test environment.

## Disclosure

- Do not publish an exploit or vulnerability before the maintainer has had a reasonable opportunity
  to investigate and coordinate remediation.
- Do not disclose private signing material or other sensitive information.
- A discovery report should distinguish reproducible findings from speculation.

## After publication

The repository owner should enable GitHub private vulnerability reporting and verify that the
repository's reporting controls are visible and functioning.
