# Crafttory — API Contract (Proposed)

This is the planning contract for the API, not an implemented service. Use `/api/v1` as the versioned base path. All entity identifiers in request/response contracts are UUIDs unless a public reference code is explicitly named.

## Public catalogue

| Method | Endpoint | Responsibility |
|---|---|---|
| GET | `/api/v1/categories` | List active categories |
| GET | `/api/v1/products` | List active/available products; support pagination and filters |
| GET | `/api/v1/products/{slug}` | Product details and fixed-price/quote-only information |
| GET | `/api/v1/packages` | List active/available gift packages |
| GET | `/api/v1/packages/{slug}` | Package details, contents and pricing information |

Catalogue pricing is in INR (`currencyCode: "INR"`; display as `₹`). An offering may have fixed pricing or require a quote. Public catalogue responses must identify which applies.

Products are eligible for public listing and selection only when both the product and its category are active and the product is available. Use the same package-availability rule for `GET /api/v1/packages`, `GET /api/v1/packages/{slug}` and enquiry submission: a package is eligible only when the package and its category are active and the package is available, and every active product component in its current contents references a product and category that are both active while the product is available. Active custom components do not depend on product availability; deactivated package components are omitted from future package contents. Do not silently drop or substitute an unavailable product component. Exclude ineligible packages from the public list and do not return them as selectable package details. Enquiry submission must revalidate this rule server-side under the package-content locking protocol described in the database design; if a package became ineligible after browsing, reject the request with `409 Conflict`.

## Public enquiries

| Method | Endpoint | Responsibility |
|---|---|---|
| POST | `/api/v1/enquiries` | Validate and submit one multi-item customer enquiry |

No public status lookup is specified. Add one only after defining an unguessable reference mechanism and limiting data disclosure. Public APIs must not expose admin notes, unrelated customer records, internal admin information or unnecessary internal identifiers. Add rate limiting or abuse protection to public submission where appropriate.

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
      "quantity": 1,
      "customizationDetails": "Preferred colours"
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
- UUIDs must identify active, available catalogue entries. Apply the agreed availability rules consistently.
- Never trust a browser-supplied price, line total, catalogue name snapshot or enquiry total.
- A selected package must pass the same computed availability rule used by public catalogue reads. The server resolves it and snapshots package contents within one transaction using compatible locks with package-content administration; see the database design for lock order and transaction requirements.

### Submission response

Return `201 Created` with one server-generated reference and an acknowledgement that this is an enquiry received for follow-up, not a confirmed order:

```json
{
  "referenceCode": "server-generated-public-reference",
  "status": "NEW",
  "message": "Your enquiry has been received. Our team will follow up.",
  "currencyCode": "INR",
  "pricing": {
    "knownSubtotal": 1200.00,
    "knownSubtotalIsEstimate": true,
    "estimatedTotal": null,
    "requiresQuote": true
  },
  "items": [
    {
      "type": "PRODUCT",
      "name": "Server-resolved item name",
      "quantity": 1,
      "unitPrice": 1200.00,
      "lineTotal": 1200.00
    },
    {
      "type": "PACKAGE",
      "name": "Server-resolved package name",
      "quantity": 1,
      "unitPrice": null,
      "lineTotal": null,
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
      "quantity": 1,
      "unitPrice": null,
      "lineTotal": null
    }
  ]
}
```

This response is illustrative. The server resolves current catalogue names/descriptions and pricing and persists immutable item snapshots. For each `PACKAGE` item, the response must also include `components`, populated from `enquiry_item_components` snapshots: component type, product reference where applicable, snapshot name and description, quantity per package, and component customization details. Do not reconstruct these from the current package catalogue.

For quote-only or unpriced custom items, unit price and line total are null. Enforce `lineTotal = unitPrice * quantity` whenever both are present; reject or omit client-supplied amounts. A known subtotal may sum calculable lines and must be explicitly labelled as an estimate (for example with `knownSubtotalIsEstimate: true`). The complete estimated total is null if any requested line cannot be priced. Any estimate is informational, not a final confirmed order amount or payment request. Do not return private delivery/customer fields or admin notes unnecessarily.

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
| GET/PUT | `/api/v1/admin/products/{id}` | Read/update product, images, availability and fixed/quote-only pricing |
| GET/POST | `/api/v1/admin/packages` | List/create packages |
| GET/PUT | `/api/v1/admin/packages/{id}` | Read/update package, availability, pricing and contents |

Package contents support either a product reference or a named custom component, never both or neither. Package-content edits must lock the parent package before changing child components, using the same lock order as enquiry snapshot creation. Use deactivation or editing rather than destructive deletion; package component records referenced by enquiry snapshots cannot be physically deleted. Catalogue/package edits must not mutate historical enquiry snapshots.

Products and packages require an existing category. An inactive category hides its products from public catalogue routes. A package is eligible for new enquiries only when the package and its category are active and available, and every active product component and that product's category are active and available. Public package listing/detail and enquiry submission enforce the same rule; an unavailable component makes the entire package unavailable rather than being silently omitted.

## Admin enquiry management

| Method | Endpoint | Responsibility |
|---|---|---|
| GET | `/api/v1/admin/enquiries` | Paginated/filterable enquiry list |
| GET | `/api/v1/admin/enquiries/{id}` | Enquiry and item snapshot details, including admin-only notes |
| PATCH | `/api/v1/admin/enquiries/{id}/status` | Update workflow status |
| PATCH | `/api/v1/admin/enquiries/{id}/notes` | Update internal notes |

`GET /api/v1/admin/enquiries/{id}` must return the persisted item snapshots. For package items, include the package contents captured in `enquiry_item_components` at submission, including component type, product reference where applicable, snapshot name, description, per-package quantity and customization details. Never look up current package contents to render an old enquiry; catalogue edits must not change the historical detail.

Submitted `enquiry_items` and `enquiry_item_components` are immutable through ordinary admin operations. Status and internal-note updates do not alter them. Any future correction workflow must be explicit and auditable rather than silently overwriting snapshot values. Admin notes are editable at `PATCH /api/v1/admin/enquiries/{id}/notes` and are never included in public responses.

The statuses are `NEW`, `CONTACTED`, `CONFIRMED`, `IN_PROGRESS`, `COMPLETED`, and `CANCELLED`. Every `/api/v1/admin/**` endpoint must be protected server-side and require the ADMIN role. Public and admin DTOs must be separate; admin notes must never appear in public responses. `GET /api/v1/store-settings` may expose only explicitly public settings; secrets and internal settings must not be included.

## API conventions

- Use DTOs, not JPA entities, in controller request/response bodies.
- Validate all input with Bean Validation and service-level business rules.
- Use consistent success and error response structures.
- Return appropriate HTTP status codes (`200`, `201`, `400`, `401`, `403`, `404`, `409`, `422` where applicable, and `500` for unexpected failures).
- Paginate admin lists.
- Document validation errors in a predictable field-to-message format.
- Keep public and admin response DTOs separate where fields differ.
- Never accept client-submitted prices as authoritative; calculate only from server-owned catalogue pricing or approved server-side pricing rules.
- Do not implement online payment.
