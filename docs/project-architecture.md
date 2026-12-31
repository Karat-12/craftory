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
- Detail views: descriptions, package contents, fixed or quote-only pricing, and availability.
- Contact: contact information and enquiry entry point.
- Enquiry: validated multi-item request form with one customer and delivery record, item-level customization, and a submission acknowledgement.

### Admin

- Login.
- Dashboard summary.
- Product management.
- Package management, including catalogue products and custom components as contents.
- Category management.
- Enquiry management, including item snapshots, internal notes and status.
- Store settings, including contact details and other centrally managed values.

Admin routes must be protected in the UI for a good user experience, but the API remains the authoritative security boundary.

## 4. Backend feature areas

- `auth`: admin login and token lifecycle.
- `user`: admin account and role information.
- `category`: catalogue grouping.
- `product`: individual gift items and fixed/quote-only pricing.
- `giftpackage`: curated packages and product/custom package components.
- `enquiry`: customer/delivery record, multi-item request, immutable item snapshots and status workflow.
- `security`: JWT processing, password encoding and authorization.
- `common`: shared response models, validation and exception handling.

Keep the existing Java base package `in.crafttory.crafttory_backend`.

## 5. Core customer journey

1. Visitor opens the storefront from a social link.
2. Visitor browses active products and packages.
3. Visitor adds one or more products, packages and/or custom add-ons to a single enquiry and supplies per-item customization.
4. Visitor provides one set of contact and delivery information, or indicates that the delivery address will be provided later.
5. Frontend validates required fields and submits item references, quantities and customization; it does not submit trusted prices.
6. Backend validates the request, resolves catalogue references and pricing, and stores the enquiry with status `NEW`.
7. Backend snapshots the selected item names/descriptions, quantities, applicable price and calculable line totals in INR. Quote-only or unpriced custom lines remain unpriced; any estimate is explicitly not a final order amount.
8. Frontend displays the enquiry reference and states that the team will follow up. Submission does not confirm the order or initiate payment.
9. Admin reviews the enquiry and its snapshots, contacts the customer and updates its status.

## 6. Admin workflow

1. Admin signs in.
2. Backend validates credentials and issues a JWT.
3. Frontend uses the token for protected API requests.
4. Admin manages products, categories, packages and package contents; prices and availability remain backend-owned.
5. Admin reviews multi-item enquiries, internal notes and price snapshots, then updates workflow status.
6. Backend verifies ADMIN authorization on every protected endpoint.

## 7. Data ownership and pricing

- Products and gift packages are separate catalogue entities, both priced as fixed or quote-only in INR.
- A package can contain catalogue products and/or named custom components.
- An enquiry has one customer/delivery record, one server-generated reference, and one or more product, package or custom enquiry items.
- Enquiry items retain immutable server-resolved name, description, quantity, customization and pricing snapshots. Historical snapshots do not change when catalogue data changes.
- Client-submitted amounts are never authoritative. Custom items without a server-side pricing rule have null price snapshots.
- A known subtotal may include calculable lines. A complete estimated total is available only when all lines are calculable. Estimates are not confirmed order amounts.
- Internal admin notes are kept separate from customer-facing data.
- No payment processing is part of the customer journey.

## 8. External services

- Image hosting: Cloudinary or an equivalent service. Store URLs and metadata in PostgreSQL, not image binaries.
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
