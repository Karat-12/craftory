# First Codex Prompt — Crafttory

You are working inside the existing Crafttory repository. Read `AGENTS.md`, `README.md`, and every file in `docs/` before making changes.

## Important constraints
- Preserve the root folders `frontend/` and `crafttory-backend/`.
- Preserve the backend base package `in.crafttory.crafttory_backend`.
- Preserve Java 22 and the existing generated Spring Boot configuration unless inspection reveals a concrete incompatibility.
- Do not replace dependencies or rewrite project configuration wholesale.
- Do not expose, print, commit or invent secrets.
- Do not begin implementation until you have inspected the existing source tree and reported what is already present.

## Task 1 — Repository audit only
1. Inspect the frontend and backend directory trees.
2. Inspect frontend `package.json`, Next.js config, TypeScript config and current app files.
3. Inspect backend `pom.xml`, application properties, main application class, test tree and migration directory.
4. Inspect `.gitignore` files and identify any accidentally tracked secrets.
5. Compare the actual repository against `AGENTS.md` and the architecture/API/database documents.

## Task 2 — Report findings
Return:
- Existing implementation and dependencies.
- Missing folders/files.
- Configuration issues or risks.
- Any differences between documentation and actual code.
- A recommended sequence of small implementation phases.
- Any database-design decisions that must be confirmed before the first migration.

## Task 3 — Stop and wait
Do not implement features, create migrations, alter the database, install packages, rename folders, or delete files in this first pass. Wait for approval after presenting the audit.

The selected design is Luxury Editorial with rich, smooth, purposeful motion. The public customer journey requires no customer login. Admin access must be protected by backend JWT authentication and ADMIN authorization. Online payment is out of scope unless separately approved.
