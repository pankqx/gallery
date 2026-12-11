# AGENTS.md: Gallery — Android gallery and file manager

Instructions for AI coding agents (Claude Code, Codex, Cursor, Copilot and others) working in this repository. People can read it too.

## What this is
A simple, fast Android gallery and file manager for Pankaj's own phone: photos grouped by day, albums, file browsing.

## Stack
Kotlin + Jetpack Compose, Gradle (Kotlin DSL).

## Run it
```bash
./gradlew assembleDebug
./gradlew installDebug   # with a phone connected
```

## Deploy
APK built locally or in GitHub Actions.

## Layout
- `.github/`: GitHub Actions (build / deploy)
- `app/`: app module / source

## Project rules
- Ask for storage permissions only when needed and handle denial gracefully.

## Owner rules (same in every one of Pankaj's repos)

### Git identity: hard rule
- Author every commit as the owner only:
  ```bash
  git config user.name "pankqx"
  git config user.email "pankqx@gmail.com"
  ```
- Never commit with `17rhytms@gmail.com` or any other email.
- No `Co-Authored-By` lines, no "Generated with ..." lines, no AI or tool names and no session links in commit messages, PR titles or PR descriptions.
- Small commits with plain messages that say what changed. Never push a broken build to `main`.

### Safety
- Never commit secrets: `.env` files, API keys, tokens, service-role keys, passwords. Keep `.env.example` (if any) up to date with the names only.
- Do not commit `node_modules/`, build output, caches or editor junk.
- Do not add a dependency without saying what it does and why it is needed.

### Working with Pankaj
- Pankaj rebuilds and extends these projects himself with his private build guides. When he asks how something works or asks for help with a step, explain it in plain English and give a hint first. Write the full solution only when he asks for it.
- Prefer readable code over clever code. Add a short comment where the reason is not obvious.
- Update the README when setup or behaviour changes.
