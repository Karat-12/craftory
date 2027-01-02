# Crafttory — API Contract

This documents the implemented API. Use `/api/v1` as the versioned base path. All entity identifiers in request/response contracts are UUIDs unless a public reference code is explicitly named.

## Public catalogue

| Method | Endpoint | Responsibility |
|---|---|---|
| GET | `/api/v1/categories` | List active categories |
| GET | `/api/v1/products` | List active/available products; support pagination, category filtering and sorting |
| GET | `/api/v1/products/{slug}` | Available product details, variants and personalization fields; no price |
| GET | `/api/v1/packages` | List active gift packages, availability and configured contents |
| GET | `/api/v1/packages/{slug}` | Active package details, availability and configured contents; no price |

Public catalogue responses never include product/package prices, pricing modes, price sorting or customer totals. Customers select gifts and quantities and receive a personalized quotation from the business. Legacy price columns remain internal for compatibility; new imported products are unpriced and unavailable until an Admin configures fulfilment.

Products are eligible for public listing and selection only when the product and its product category are active, the product is available, and fulfilment is configured. `READY_STOCK` requires positive stock. Public package browsing can show active unavailable packages so an unfinished offering is clear; unavailable packages cannot be submitted. A selectable package must be active, available, have active contents and contain only eligible product components. Gift-package tiers are not product categories. Enquiry submission revalidates eligibility server-side; reject stale or unavailable selections with `409 Conflict`.

Catalogue list routes return a paginated `{ content, page, size, totalElements, totalPages }` response. Product lists accept `categoryId`; no price-based sort or filter is available. Packages accept `featured=true` to return only featured entries. Package views include active configured components ordered by `displayOrder`.

## Public enquiries

| Method | Endpoint | Responsibility |
|---|---|---|
| POST | `/api/v1/enquiries` | Validate and submit one multi-item customer enquiry |

Public submissions are rate limited and accept an optional `Idempotency-Key` header. Public APIs do not expose admin notes, quotations, financial data, internal notifications or unrelated customer records.

### Enquiry submission payload

The request contains one customer/delivery record and one or more requested items. Each item can be a product, package or custom item/add-on. The client must not submit an authoritative price or total.

```json
{
  "customer": {
    "name": "Example Customer",
    "phone": "9999999999",
    "email": "customer@example.com"
  },
  "occasion": "Birthday",
  "recipient": {
    "name": "Recipient"
  },
  "delivery": {
    "requestedDate": "2027-01-15",
    "addressProvidedLater": false,
    "address": {
      "line1": "Example address",
      "line2": null,
      "city": "Example city",
      "state": "Example state",
      "postalCode": "000000",
      "countryCode": "IN"
    }
  },
  "budget": {
    "amount": 2500.00,
    "currencyCode": "INR"
  },
  "message": "Please contact me about this request.",
  "items": [
    {
      "type": "PRODUCT",
      "productId": "123e4567-e89b-12d3-a456-426614174000",
      "variantId": "123e4567-e89b-12d3-a456-426614174003",
      "quantity": 1,
      "customizationDetails": "Preferred colours",
      "personalization": {
        "name": "Aarav",
        "message": "With love",
        "photo": "https://res.cloudinary.com/example/image/upload/photo.jpg"
      }
    },
    {
      "type": "PACKAGE",
      "packageId": "123e4567-e89b-12d3-a456-426614174001",
      "quantity": 1,
      "customizationDetails": null
    },
    {
      "type": "CUSTOM",
      "name": "Additional custom item",
      "description": "Customer-described add-on",
      "quantity": 1,
      "customizationDetails": "Please discuss options"
    }
  ]
}
```

The example values are illustrative, not catalogue definitions. When `addressProvidedLater` is true, the address may be omitted. When false, required address fields must be provided. `customer.email`, recipient details, occasion, requested date, budget and free-text message are optional where appropriate; name, phone, and at least one valid item are required.

Item shape rules:

- `PRODUCT` requires `productId` and forbids `packageId` and custom `name`.
- `PACKAGE` requires `packageId` and forbids `productId` and custom `name`.
- `CUSTOM` requires a non-blank `name` and forbids both catalogue IDs.
- `quantity` must be a positive integer.
- `customizationDetails` is per-item. Do not overload it with a price.
- `variantId` must identify an active, available variant configured for the selected product.
- `personalization` values must match the product's configured fields; required fields must be provided. Photo uploads use the customer upload endpoint and accepted Cloudinary URLs.
- UUIDs must identify active, available catalogue entries. Apply the agreed availability rules consistently.
- Never trust a browser-supplied price, line total, catalogue name snapshot or enquiry total.
- A selected package must pass the same computed availability rule used by public catalogue reads. The server resolves it and snapshots package contents within one transaction using compatible locks with package-content administration; see the database design for lock order and transaction requirements.

### Submission response

Return `201 Created` with one server-generated reference and an acknowledgement that this is an enquiry received for follow-up, not a confirmed order. The public response contains no prices or totals:

```json
{
  "referenceCode": "server-generated-public-reference",
  "status": "NEW",
  "message": "Your order request has been received. Our team will follow up with a personalized quotation.",
  "items": [
    {
      "type": "PRODUCT",
      "name": "Server-resolved item name",
      "quantity": 1
    },
    {
      "type": "PACKAGE",
      "name": "Server-resolved package name",
      "quantity": 1,
      "components": [
        {
          "type": "PRODUCT",
          "productId": "123e4567-e89b-12d3-a456-426614174002",
          "name": "Snapshot component name",
          "description": "Snapshot component description",
          "quantityPerPackage": 1,
          "customizationDetails": null
        },
        {
          "type": "CUSTOM",
          "productId": null,
          "name": "Snapshot custom component name",
          "description": "Snapshot custom component description",
          "quantityPerPackage": 1,
          "customizationDetails": "Snapshot component instructions"
        }
      ]
    },
    {
      "type": "CUSTOM",
      "name": "Additional custom item",
      "quantity": 1
    }
  ]
}
```

This response is illustrative. The server resolves current catalogue names/descriptions and persists immutable item snapshots, variants, personalization and package components. Do not reconstruct historical package components from the current catalogue. The response is not a quotation or confirmation.

The server generates the human-readable reference from a database sequence (for example, `CT-` plus a zero-padded sequence value). PostgreSQL sequence allocation is atomic across concurrent requests and instances; a unique constraint on `reference_code` remains the final safeguard. Gaps after failed transactions are acceptable. The reference is not an authentication secret.

## Store settings

| Method | Endpoint | Responsibility |
|---|---|---|
| GET | `/api/v1/store-settings` | Return the allowlisted public storefront settings, such as contact email, phone, social links and display name |
| GET | `/api/v1/admin/store-settings` | Return all admin-managed store settings |
| PUT | `/api/v1/admin/store-settings` | Replace admin-managed store settings |

Only explicitly public fields may be returned by the public endpoint. The admin read/update endpoints require the ADMIN role. Do not return credentials, integration secrets, internal operational settings or other non-public values from the public endpoint.

## Admin image uploads

| Method | Endpoint | Responsibility |
|---|---|---|
| POST | `/api/v1/admin/images/products` | Upload an image for a product |
| POST | `/api/v1/admin/images/packages` | Upload an image for a gift package |
| POST | `/api/v1/customer/personalization-images` | Upload a customer personalization photo with existing Cloudinary validation |

Both endpoints require an ADMIN JWT and accept `multipart/form-data` with a required `file` part. The server verifies JPG, PNG or WebP file signatures and limits images to 10 MB; the client filename and MIME type are not used to determine the stored format or resource folder. Images are stored under the fixed Cloudinary folders `crafttory/products` and `crafttory/packages`. The response contains `secureUrl`, `publicId`, `format`, `bytes`, `width` and `height`. Only the HTTPS URL should be stored in the existing product/package `image_url` field. Cloudinary credentials are backend environment variables and must never be returned to the frontend.

Return `201 Created` on success, `400 Bad Request` for an empty or unsupported image, `401 Unauthorized` or `403 Forbidden` when admin authorization fails, `413 Payload Too Large` above the configured limit, `502 Bad Gateway` for an upstream upload failure, and `503 Service Unavailable` when Cloudinary is not configured. Configure `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY` and `CLOUDINARY_API_SECRET` only in the backend environment. No schema migration is required.

## Admin authentication

| Method | Endpoint | Responsibility |
|---|---|---|
| POST | `/api/v1/admin/auth/login` | Authenticate admin and issue JWT |
| GET | `/api/v1/admin/auth/me` | Return current authenticated admin profile |

Do not add public registration. Decide refresh-token/logout behavior and token storage strategy during security design. Avoid storing long-lived sensitive tokens in insecure browser storage.

## Admin catalogue management

| Method | Endpoint | Responsibility |
|---|---|---|
| GET/POST | `/api/v1/admin/categories` | List/create categories |
| GET/PUT | `/api/v1/admin/categories/{id}` | Read/update category, activation and display order |
| GET/POST | `/api/v1/admin/products` | List/create products |
| GET/PUT | `/api/v1/admin/products/{id}` | Read/update product, variants, personalization, images, fulfilment and availability |
| GET/POST | `/api/v1/admin/packages` | List/create packages |
| GET/PUT | `/api/v1/admin/packages/{id}` | Read/update package tier, availability, images and contents |
| POST | `/api/v1/admin/catalogue/import` | Idempotently import the approved 10 product categories and 83 unavailable, unpriced products |

Package contents support either a product reference or a named custom component, never both or neither. Package-content edits must lock the parent package before changing child components, using the same lock order as enquiry snapshot creation. Use deactivation or editing rather than destructive deletion; package component records referenced by enquiry snapshots cannot be physically deleted. Catalogue/package edits must not mutate historical enquiry snapshots.

Products and packages require an existing category. An inactive category hides its products and packages from public catalogue routes. Public package listing/detail can show an active package marked unavailable, but enquiry submission accepts it only when the package and its category are active and the package and all active product components are available. Empty packages remain editable in Admin but cannot be marked available or selected for an enquiry.

## Admin enquiry management

| Method | Endpoint | Responsibility |
|---|---|---|
| GET | `/api/v1/admin/enquiries` | Paginated/filterable enquiry list |
| GET | `/api/v1/admin/enquiries/{id}` | Enquiry and item snapshot details, including admin-only notes |
| PATCH | `/api/v1/admin/enquiries/{id}/status` | Update workflow status with transition validation |
| PATCH | `/api/v1/admin/enquiries/{id}/notes` | Update internal notes |
| GET/POST | `/api/v1/admin/enquiries/{id}/quotations` | Read history or prepare a new quotation revision |
| POST | `/api/v1/admin/enquiries/{id}/quotations/{quoteId}/send` | Explicitly queue the quotation email |
| POST | `/api/v1/admin/enquiries/{id}/quotations/{quoteId}/decision` | Record customer acceptance/rejection and channel |
| GET | `/api/v1/admin/financials` or `/api/v1/admin/reports/financials` | Read actual collections, expenses, P&L and order counts; accepts `from`/`to` dates |
| GET | `/api/v1/admin/financials/enquiries/{id}` | Read an order's actual financial ledger |
| POST | `/api/v1/admin/financials/enquiries/{id}/entries` | Append a collection, expense or correction entry |
| GET | `/api/v1/admin/notifications/failed` | List failed transactional notifications |
| POST | `/api/v1/admin/notifications/{id}/retry` | Manually retry a failed notification |

`GET /api/v1/admin/enquiries/{id}` must return the persisted item snapshots. For package items, include the package contents captured in `enquiry_item_components` at submission, including component type, product reference where applicable, snapshot name, description, per-package quantity and customization details. Never look up current package contents to render an old enquiry; catalogue edits must not change the historical detail.

Submitted `enquiry_items` and `enquiry_item_components` are immutable through ordinary admin operations. Status and internal-note updates do not alter them. Any future correction workflow must be explicit and auditable rather than silently overwriting snapshot values. Admin notes are editable at `PATCH /api/v1/admin/enquiries/{id}/notes` and are never included in public responses.

The statuses are `NEW`, `CONTACTED`, `QUOTATION_PREPARED`, `AWAITING_CUSTOMER_CONFIRMATION`, `CONFIRMED`, `IN_PROGRESS`, `COMPLETED`, and `CANCELLED`. Every `/api/v1/admin/**` endpoint is protected server-side and requires the ADMIN role. Public and admin DTOs are separate; financial entries, quote history and admin notes never appear in public responses. Financial reports include actual collections and recorded expenses only, not quotations.

## API conventions

- Use DTOs, not JPA entities, in controller request/response bodies.
- Validate all input with Bean Validation and service-level business rules.
- Use consistent success and error response structures.
- Return appropriate HTTP status codes (`200`, `201`, `400`, `401`, `403`, `404`, `409`, `422` where applicable, and `500` for unexpected failures).
- Paginate admin lists.
- Document validation errors in a predictable field-to-message format.
- Keep public and admin response DTOs separate where fields differ.
- Never return public catalogue prices or calculate customer selling totals. Accept no client-submitted prices as authoritative.
- Do not implement online payment.

## Notifications and financial records

Successful order submission persists the enquiry, immutable item snapshots and one consolidated business notification event in a transaction. Email delivery is asynchronous; provider failure does not roll back an order. Only an Admin action to send a quotation creates a customer quotation email. Resend configuration is server-only: `RESEND_API_KEY`, `RESEND_FROM`, `RESEND_NOTIFICATION_TO` and optional `RESEND_DAILY_LIMIT`. Failed deliveries are visible through the Admin notification routes and can be manually retried.

Financial entries are Admin-only. Each collection is an individual customer payment; expenses use `PRODUCT`, `WRAPPING`, `DELIVERY`, `ADDITIONAL` or `OTHER`. Corrections append a new entry with a reason and `correctionOf`; they never overwrite history. Reports sum actual collections and expense entries for the requested date range. Net profit/loss is actual collections minus expenses; quotation amounts are excluded.
