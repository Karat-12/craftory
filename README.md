# Crafttory

Premium gifting storefront and enquiry-management platform.

## Project structure

```text
craftory/
├── frontend/             # Next.js customer storefront and admin UI
├── crafttory-backend/    # Spring Boot REST API
├── docs/                 # Architecture, database and API documentation
├── AGENTS.md             # Instructions for Codex and contributors
└── README.md
```

## Product goals
- Public customer storefront; no customer registration.
- Browse products and curated gift packages.
- Submit one enquiry containing multiple products, gift packages and/or custom add-ons, without online payment.
- Protected admin dashboard for enquiry management.
- Admin-managed categories, products, gift packages, internal enquiry notes and public store settings.
- Product and package data, availability and fixed-price/quote-only pricing are backend-driven; currency is INR.
- Enquiries retain server-generated item and pricing snapshots, and remain enquiries until explicitly confirmed by the team.
- Development-only demo catalogue data is available as an explicit opt-in; it is never production catalogue content.

## Technology
- Frontend: Next.js App Router, TypeScript, Tailwind CSS, Framer Motion, Lucide React.
- Backend: Spring Boot, Java 22, Maven, Spring Data JPA, Spring Security, Validation, PostgreSQL, Flyway and JWT for admin access.

## Local development

### Frontend
```powershell
cd frontend
Copy-Item .env.example .env.local
npm run dev
```
Open `http://localhost:3000`.

### Backend
Run the backend with `crafttory-backend` as the working directory. Spring Boot imports the optional `.env` file from that directory; process environment variables may also be used. Flyway runs on startup, so do not point this at `crafttory_db` until applying the prepared migrations there is explicitly approved. The runtime role and Flyway migration-owner role must be separate, and the migration credentials are mandatory.

```powershell
cd crafttory-backend
$env:DB_URL = "jdbc:postgresql://localhost:5432/<approved-database>"
$env:DB_USERNAME = "<runtime-role>"
$env:DB_PASSWORD = "<runtime-password>"
$env:DB_FLYWAY_USERNAME = "<migration-owner-role>"
$env:DB_FLYWAY_PASSWORD = "<migration-owner-password>"
$env:CRAFTTORY_JWT_SECRET = "<at-least-32-random-bytes>"
$env:CRAFTTORY_FRONTEND_ORIGIN = "http://localhost:3000"
$env:CRAFTTORY_ADMIN_NAME = "<initial-admin-name>"
$env:CRAFTTORY_ADMIN_EMAIL = "<initial-admin-email>"
$env:CRAFTTORY_ADMIN_PASSWORD = "<at-least-12-characters>"
.\mvnw.cmd spring-boot:run
```
The API runs on `http://localhost:8080` unless configured otherwise. Admin bootstrap variables are optional as a group; when supplied, they create an initial ADMIN with a BCrypt-hashed password if that email is not already present. Flyway stores its history in the separately permissioned `crafttory_flyway` schema; a DBA must provision the schemas and grants described in [local-database-permissions.sql](docs/local-database-permissions.sql) before running migrations. The runtime role must not own the database or have access to Flyway metadata.

### Development-only catalogue samples
`crafttory-backend/src/main/resources/db/dev-seed.sql` contains clearly labelled demo categories, products and a package with both product and custom components. The names and fixed amounts are illustrative placeholders, not approved catalogue data. The seed is not part of Flyway and is disabled by default.

To opt in, first create and verify a separate local development database named exactly `crafttory_dev_db`. The `dev` profile requires `DEV_DB_URL`, `DEV_DB_USERNAME`, `DEV_DB_PASSWORD`, `DEV_DB_FLYWAY_USERNAME` and `DEV_DB_FLYWAY_PASSWORD`; it does not fall back to `crafttory_db` or the runtime role for Flyway. Provision a private `crafttory_flyway` schema in that development database for migration history. Set `CRAFTTORY_DEV_SEED_MODE=always` to apply the idempotent demo seed after Flyway. The seed SQL itself rejects any database other than `crafttory_dev_db`; never use demo data as production catalogue content.

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:DEV_DB_URL = "jdbc:postgresql://localhost:5432/crafttory_dev_db"
$env:DEV_DB_USERNAME = "<development-role>"
$env:DEV_DB_PASSWORD = "<development-password>"
$env:DEV_DB_FLYWAY_USERNAME = "<development-migration-role>"
$env:DEV_DB_FLYWAY_PASSWORD = "<development-migration-password>"
$env:CRAFTTORY_DEV_SEED_MODE = "always"
.\mvnw.cmd spring-boot:run
```

### Build checks
Frontend:
```powershell
npm run lint
npx tsc --noEmit
npm run build
```
Backend:
```powershell
.\mvnw.cmd clean verify
```

## Environment configuration
Use `frontend/.env.example` as the template for `.env.local`. Copy `crafttory-backend/.env.example` to `crafttory-backend/.env`; Spring Boot imports it when launched from the backend directory. The example file contains placeholders only. Never commit populated environment files, database passwords, JWT secrets or third-party API keys.

The contact page reads its public email, phone and social links from `/api/v1/store-settings`. Admin catalogue and store settings changes are persisted through the protected backend APIs. V2 adds the singleton `store_settings` table; it is additive and must not be applied to the real database without explicit approval.

### Cloudinary image uploads
The admin product and gift-package forms can upload JPG, PNG and WebP images (up to 10 MB) through the authenticated backend. The backend verifies the file signature, stores images in `crafttory/products` or `crafttory/packages`, and returns a Cloudinary HTTPS delivery URL that is saved in the existing `image_url` field. Existing image URLs remain editable for compatibility. No database migration is required.

Configure these variables in the backend process/deployment environment; do not put them in `NEXT_PUBLIC_*` variables or frontend configuration:

```text
CLOUDINARY_CLOUD_NAME=<Cloudinary cloud name>
CLOUDINARY_API_KEY=<Cloudinary API key>
CLOUDINARY_API_SECRET=<Cloudinary API secret>
```

They are listed as placeholders in `crafttory-backend/.env.example`. The upload API is `POST /api/v1/admin/images/products` or `POST /api/v1/admin/images/packages`, with a `multipart/form-data` field named `file`; both endpoints require an authenticated ADMIN JWT. Uploads return `503` until all Cloudinary settings are configured.

## Documentation
- [Project architecture](docs/project-architecture.md)
- [Database design](docs/database-design.md)
- [API documentation](docs/api-documentation.md)
- [Codex instructions](AGENTS.md)

## Deployment intention
- Frontend: Vercel
- Backend: Render
- Database: managed PostgreSQL

Deployment configuration and production secrets should be added only after local functionality and security have been verified.
