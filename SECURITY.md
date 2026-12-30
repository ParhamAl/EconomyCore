# Security Policy

## Supported Versions

| Version | Supported |
| --- | --- |
| `1.0.x` | :white_check_mark: Supported |
| `< 1.0.0` | :x: Not supported |

---

## Scope

Security reports are especially welcome for:

- Item duplication or economy balance exploits (`/sell`, `/shop`, `/ah`, `/orders`, `/billford`, Amethyst Tools)
- Permission bypasses (especially `economy.admin` or `economy.command.*` nodes)
- SQL / MongoDB injection or data corruption issues
- Folia / async concurrency crashes or thread-safety exploits
- Remote code execution, command injection, or unintended backdoors

---

## Reporting a Vulnerability

Please **do not** disclose exploitable bugs or duplication glitches in public GitHub issues.

Instead, report them privately using **GitHub Private Vulnerability Reporting**:

1. Go to the **Security** tab of this repository.
2. Click **Report a vulnerability** (GitHub Security Advisory).
3. Include:
   - Affected server software & Minecraft version (e.g., Paper 1.20.4, Folia 1.21.4)
   - EconomyCore version & database backend (SQLite / MariaDB / MySQL / MongoDB)
   - Clear reproduction steps or proof of concept
   - Impact assessment and suggested fix (if known)

We will acknowledge reports as quickly as possible and coordinate a fix before public disclosure.
