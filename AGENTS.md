# Crafttory — Project Instructions for Codex

## 1. Project purpose
Crafttory is a premium gifting brand website. Customers, primarily arriving from Instagram, should be able to explore products and curated gift packages, understand available customization, and submit an enquiry/order request. Customers do not need accounts. A separate authenticated admin area manages the catalogue and enquiries.

This repository already has a frontend and backend. Work with the existing code; do not recreate or replace either application.

## 2. Existing repository structure
Keep these names and locations:
- `frontend/` — Next.js application.
- `crafttory-backend/` — Spring Boot application.
- `docs/` — project documentation.
- `AGENTS.md` — these instructions.
- `README.md` — project overview and setup.

Do not rename `crafttory-backend`. Preserve the existing Spring Boot base package:
`in.crafttory.crafttory_backend`

## 3. Technology stack
### Frontend
- Next.js App Router
- TypeScript
- Tailwind CSS
- Framer Motion
- Lucide React

### Backend
- Spring Boot (retain the generated project configuration)
- Java 22
- Maven
- Spring Web MVC
- Spring Data JPA
- Spring Security
- Bean Validation
- PostgreSQL
- Flyway migrations
- JWT authentication for admin access

Use the dependencies already present in `pom.xml`. Do not replace Spring Boot 4.x starters with older starter names or restructure the generated project without a concrete reason.

## 4. Brand and visual direction
Chosen direction: **Luxury Editorial**.
Chosen animation intensity: **Rich and smooth**.

Visual principles:
- Premium, warm, thoughtful, romantic gifting aesthetic.
- Palette: warm cream, soft blush pink, champagne, muted beige, and warm brown. Use restrained accent colors.
- Elegant display typography paired with highly readable body typography.
- Generous whitespace, strong visual hierarchy, refined borders and subtle shadows.
- High-quality, large product and lifestyle photography.
- Gift-wrap, ribbon, handwritten-card and floral details may appear as restrained visual motifs.
- The site must feel like a real independent gifting brand, not a generic SaaS template or generic AI-generated landing page.
- Mobile-first responsive design. Instagram traffic is an important entry point.

### Motion
Use Framer Motion for polished transitions and purposeful interactions:
- Gentle page and section entrance transitions.
- Staggered reveals for product/package collections.
- Refined hover and press feedback.
- Smooth navigation and modal/drawer transitions.
- Subtle image movement or reveal effects where appropriate.

Motion must remain performant, accessible, and purposeful. Respect `prefers-reduced-motion`. Avoid constant movement, excessive parallax, long blocking animations, and animation that interferes with ordering.

## 5. Customer experience
Public pages should include:
- Home
- About
- Collections / packages
- Product or package detail views as appropriate
- Contact
- Enquiry / order form

The customer must be able to browse without signing in. Keep the primary journey clear:
1. Discover Crafttory.
2. Browse gift products and packages.
3. Understand contents, price, availability and customization options.
4. Submit an enquiry/order request.
5. Receive a clear confirmation that the request was submitted and that the team will follow up.

Do not implement online payment.

## 6. Catalogue and package rules
Products and gift packages are separate database concepts.
- A product is an individual catalogue item.
- A package is a curated offering made from one or more products and/or package components.
- A package can contain catalogue products and custom components (such as wrapping, flowers or handmade cards) through package items.
- Admins must be able to create and edit packages and their contents without frontend code changes.
- Prices, package contents, availability, categories and descriptions must come from the backend. Do not hardcode business catalogue data in UI components.
- Catalogue products and gift packages support fixed-price and quote-only pricing.
- Currency is INR (`INR` in API/database contracts; display as `₹`).
- Support active/inactive and availability states.
- Use UUID identifiers consistently and decimal-safe monetary types (`BigDecimal` in Java; numeric values with currency metadata in API contracts).

Initial package concepts discussed:
- Basic: wrapped gift.
- Gift with chocolates and/or flowers, creatively presented.
- Premium: gift, chocolates, flowers and a handmade card.

These are initial business concepts, not immutable names or fixed prices. Do not invent final prices, inventory, product names or package names. Admin should be able to configure them.

## 7. Enquiries and order requests
No customer account is required. One enquiry has one reference number and one customer/delivery record, and may contain multiple products, packages and custom items/add-ons. Capture only information needed to process the request, such as:
- Customer name
- Phone
- Email (where provided)
- One or more selected products, packages or custom items, each with a quantity and item-level customization details
- Occasion
- Recipient details (where relevant)
- Requested delivery date
- Delivery address, with an option for the customer to indicate they will provide it later
- Budget (optional)
- Message

Validate input on both frontend and backend. The main customer request entity is `enquiries`, with child `enquiry_items`. Do not trust client-submitted prices; resolve catalogue records and snapshot item names, descriptions, quantities and applicable pricing on the server. Unit prices and line totals may be null for quote-only or unpriced custom items. Store INR currency and any available pricing summary; an estimate is not a final confirmed order amount. Persist enquiry status and timestamps.

Initial statuses:
`NEW`, `CONTACTED`, `CONFIRMED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`

Do not claim an order is confirmed merely because an enquiry was submitted. Make the distinction clear in the UI. Keep internal admin notes separate from public customer-facing information.

## 8. Admin experience and security
Provide a separate protected admin area for:
- Dashboard overview
- Products
- Gift packages
- Categories
- Enquiries/orders
- Store settings

Admin capabilities should include creating, viewing, editing, activating/deactivating and managing catalogue records, plus viewing and updating enquiry status.

Security requirements:
- Admin authentication only; do not add public customer registration.
- Use Spring Security and JWT with an ADMIN role.
- Protect every admin API server-side. Hiding frontend links is not security.
- Hash passwords using an appropriate password encoder.
- Never hardcode JWT secrets or production credentials.
- Validate authorization on every protected operation.
- Avoid exposing internal exception details or secrets in API responses.
- Configure CORS narrowly for known frontend origins.

## 9. Backend architecture
Keep code organized under the existing package `in.crafttory.crafttory_backend`. Use feature-oriented packages already established where possible:
- `auth`
- `user`
- `product`
- `giftpackage`
- `category`
- `enquiry`
- `config`
- `security`
- `common`

Use DTOs for API input/output. Do not expose JPA entities directly from controllers. Keep controller, service and repository responsibilities separate. Use centralized exception handling and consistent response shapes.

## 10. Database and migrations
- PostgreSQL is the application database.
- Use Flyway for schema evolution.
- Create versioned migration files under `src/main/resources/db/migration`.
- Do not rely on Hibernate `ddl-auto=update` to manage production schema. Keep schema validation aligned with migrations.
- Never delete or rewrite an already-applied migration to change schema; add a new migration.
- Use appropriate foreign keys, indexes, unique constraints and timestamps.
- Consider soft deactivation for catalogue records referenced by existing enquiries.
- Store image URLs and relevant metadata in PostgreSQL; actual image files should be stored in an external image service such as Cloudinary, not as large database blobs.

Do not create a migration until the database design and physical schema have been reviewed and agreed. The business decisions documented in `docs/database-design.md` are confirmed; settle the remaining schema details there before migration. Do not invent credentials.

## 11. Frontend architecture
- Use the App Router and the existing `src/` structure.
- Keep reusable UI components separate from feature-specific components.
- Keep API access in service modules rather than scattering fetch calls throughout components.
- Define shared TypeScript types for API contracts.
- Include loading, empty, success and error states.
- Use semantic HTML, accessible labels, keyboard support and responsive layouts.
- Do not place secrets in `NEXT_PUBLIC_*` variables.
- Avoid unnecessary dependencies and giant single-file components.

## 12. Configuration and secrets
Use environment variables for local and deployment configuration. Provide `.env.example` files containing placeholder values only. Never commit `.env`, passwords, signing keys, API tokens or service credentials.

Known local setup from the project work:
- Frontend directory: `frontend/`
- Backend directory: `crafttory-backend/`
- Backend port: `8080`
- Frontend development port: `3000`
- PostgreSQL database name: `crafttory_db`
- PostgreSQL application user: `crafttory_app`

The database password is local-only and must not be copied into documentation or source control. Rotate it before any shared or production use.

Initial contact email configured for the project:
`karthikagrawal05@gmail.com`
Keep this centrally configurable so it can be changed without editing multiple components.

Deployment intention:
- Frontend: Vercel
- Backend: Render
- Database: managed PostgreSQL compatible with the backend deployment.

## 13. Quality and delivery rules
Before changing code:
1. Inspect the existing files and package versions.
2. Explain the intended implementation briefly.
3. Preserve working functionality and established naming.
4. Implement in small, testable phases.

After changes:
- Run relevant frontend lint/type checks and production build where practical.
- Run backend tests and Maven compile.
- Report exactly what changed, which commands were run, and any failures.
- Do not claim tests passed unless they were actually run.
- Do not silently omit errors or replace existing configuration wholesale.
- Ask before destructive changes, schema resets, dependency swaps, or changes to established architecture.

## 14. Suggested implementation phases
1. Inspect repository and finalize architecture/database/API contracts.
2. Create database migration and backend domain model.
3. Implement admin authentication and authorization.
4. Implement product, category and package management APIs.
5. Implement public catalogue APIs.
6. Implement enquiry submission and admin enquiry management.
7. Build the customer-facing storefront.
8. Build the admin dashboard.
9. Integrate image storage and configurable store settings.
10. Test, harden, document and prepare deployment.

Start by inspecting the repository. Do not generate the entire application in one unreviewed pass.
