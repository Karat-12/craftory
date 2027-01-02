# Crafttory — Project Architecture

## 1. Product overview

Crafttory is a premium gifting brand experience. The storefront is designed primarily for visitors arriving from Instagram and other social channels. Visitors can explore products and gift packages, review details and submit one enquiry containing multiple selected products, packages and/or custom add-ons. They do not create customer accounts and do not pay online.

A separate admin application area is protected by backend authentication and authorization.

## 2. High-level architecture

```text
Customer browser
    |
    v
Next.js storefront (Vercel)
    |  HTTPS REST requests
    v
Spring Boot API (Render)
    |                  \
    v                   v
PostgreSQL          Image storage service
(catalogue,          (e.g. Cloudinary;
packages, enquiries, image files outside DB)
item snapshots)

Admin browser
    |
    v
Next.js /admin area
    |  JWT-authenticated requests
    v
Spring Security protected admin API
```

## 3. Frontend areas

### Public storefront

- Home: brand story, hero, featured collections, gifting journey and calls to action.
- About: brand introduction and values.
- Collections: active products and gift packages.
- Detail views: descriptions, package contents, fulfilment state and personalization options. No public catalogue prices or calculated selling totals are shown.
- Contact: contact information and enquiry entry point.
- Enquiry: validated multi-item request form with one customer and delivery record, item-level customization, and a submission acknowledgement.

### Admin

- Login.
- Dashboard summary.
- Actual financial reports and per-order collection/expense ledger.
- Product management.
- Package management, including catalogue products and custom components as contents.
- Category management.
- Enquiry management, including item snapshots, quotations and revisions, internal notes, notification retries and status.
- Store settings, including contact details and other centrally managed values.

Admin routes must be protected in the UI for a good user experience, but the API remains the authoritative security boundary.

## 4. Backend feature areas

- `auth`: admin login and token lifecycle.
- `user`: admin account and role information.
- `category`: catalogue grouping.
- `product`: individual gift items, fulfilment, variants and configurable personalization.
- `giftpackage`: curated packages and product/custom package components.
- `enquiry`: customer/delivery record, multi-item request, immutable item snapshots, quotation history and status workflow.
- `order`: transactional notification outbox and actual financial ledger/reporting.
- `security`: JWT processing, password encoding and authorization.
- `common`: shared response models, validation and exception handling.

Keep the existing Java base package `in.crafttory.crafttory_backend`.

## 5. Core customer journey

1. Visitor opens the storefront from a social link.
2. Visitor browses active products and packages.
3. Visitor adds one or more products, packages and/or custom add-ons to a single enquiry and supplies per-item customization.
4. Visitor provides one set of contact and delivery information, or indicates that the delivery address will be provided later.
5. Frontend validates required fields and submits item references, quantities and customization; it does not submit trusted prices.
6. Backend validates availability, resolves catalogue references and stores the enquiry with status `NEW`, without trusting client-submitted prices.
7. Backend snapshots item names, descriptions, quantities, variants and personalization. Public catalogue prices and automatic order totals are not returned.
8. Frontend displays the enquiry reference and states that the team will follow up. Submission does not confirm the order or initiate payment.
9. Admin checks current rates, creates and sends a quotation revision, and records the customer's decision.
10. Admin records actual collections and expenses separately; reports calculate profit/loss from those ledger entries only.

## 6. Admin workflow

1. Admin signs in.
2. Backend validates credentials and issues a JWT.
3. Frontend uses the token for protected API requests.
4. Admin configures products, categories, packages and package contents; products remain unavailable until fulfilment is configured.
5. Admin reviews requests, prepares/sends quote revisions, records acceptance/rejection, and manages notification retries.
6. Admin records actual revenue and costs in an append-only, attributed financial ledger.
7. Backend verifies ADMIN authorization on every protected endpoint.

## 7. Data ownership and pricing

- Products and gift packages are separate catalogue entities. Legacy database price columns remain for compatibility, but public APIs and storefronts do not expose catalogue prices.
- A package can contain catalogue products and/or named custom components.
- An enquiry has one customer/delivery record, one server-generated reference, and one or more product, package or custom enquiry items.
- Enquiry items retain immutable server-resolved name, description, quantity, variant and personalization snapshots. Historical snapshots do not change when catalogue data changes.
- Quotations are versioned, customer-facing amounts; they are not actual revenue.
- Actual collections and expenses are append-only, attributed financial entries. Net profit/loss is actual collected revenue minus recorded expenses.
- Internal admin notes are kept separate from customer-facing data.
- No payment processing is part of the customer journey.

## 8. External services

- Image hosting: Cloudinary or an equivalent service. Store URLs and metadata in PostgreSQL, not image binaries.
- Transactional notifications: Resend through a PostgreSQL-backed outbox; configure provider credentials, verified sender and business recipient through environment variables.
- Deployment: Vercel for Next.js; Render for Spring Boot; managed PostgreSQL.
- Contact email: initially `karthikagrawal05@gmail.com`, centrally configurable.

## 9. Non-functional requirements

- Responsive, mobile-first and accessible.
- Fast initial page load and optimized images.
- Rich but purposeful motion, with reduced-motion support.
- Server-side validation and secure admin authorization.
- Consistent API error responses and useful frontend error states.
- No secrets in Git or browser bundles.
- Database schema managed through Flyway.
