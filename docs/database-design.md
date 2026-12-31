# Crafttory — Database Design

This design records the confirmed business decisions and the approved initial physical schema. V1 contains the catalogue, enquiry and immutable snapshot tables. The additive V2 migration adds store settings. Neither migration may be applied to the real `crafttory_db` without explicit approval.

## 1. Conventions

- Use PostgreSQL and UUID primary keys for every entity and relationship.
- Use `TIMESTAMPTZ` for timestamps, stored and returned consistently in UTC.
- Store every monetary value as `NUMERIC(12,2)`, never floating point.
- Currency is INR, represented by the ISO code `INR`. The UI may display `₹`.
- Products and gift packages support fixed-price and quote-only pricing. Store pricing modes as `VARCHAR` with a `CHECK`; fixed pricing requires a non-negative amount, while quote-only pricing requires a null amount.
- Store workflow statuses as `VARCHAR` with database `CHECK` constraints.
- Enquiries are requests, not paid or automatically confirmed orders. An estimated amount is not a final confirmed order amount.
- Catalogue records referenced by packages or enquiries should be deactivated rather than physically deleted.

## 2. Entities

### `users` — admin accounts

- `id` UUID primary key
- `name`
- `email` required, unique
- `password_hash` required
- `role` (initially `ADMIN`)
- `active`
- `created_at`, `updated_at`

No public customer accounts are created.

### `store_settings` — public store identity (added by V2)

A singleton row stores centrally managed public contact details. It contains no credentials or integration secrets.

- `id` UUID primary key
- `singleton_key` unique `SMALLINT`, constrained to `1`
- `display_name`, `contact_email` required
- `contact_phone`, `instagram_url`, `facebook_url`, `website_url` nullable
- `updated_by` nullable foreign key to `users`
- `updated_at` `TIMESTAMPTZ`, maintained by the application

The public API returns only the allowlisted identity/contact fields. Admin operations require ADMIN authorization.

### `categories`

- `id` UUID primary key
- `name`
- `slug` unique
- `description` nullable
- `active`
- `display_order`
- `created_at`, `updated_at`

Categories are required for every product and gift package.

### `products`

- `id` UUID primary key
- `category_id` required foreign key to `categories`
- `name`, `slug` (unique), `short_description`, `description`
- `pricing_mode` `VARCHAR`: `FIXED` or `QUOTE_ONLY`
- `price` `NUMERIC(12,2)`: non-negative and required for `FIXED`; null for `QUOTE_ONLY`
- `currency_code`: `INR`
- `image_url`, `image_alt`
- `available`, `active`
- `created_at`, `updated_at`

### `gift_packages`

- `id` UUID primary key
- `category_id` required foreign key to `categories`
- `name`, `slug` (unique), `short_description`, `description`
- `pricing_mode` `VARCHAR`: `FIXED` or `QUOTE_ONLY`
- `price` `NUMERIC(12,2)`: non-negative and required for `FIXED`; null for `QUOTE_ONLY`
- `currency_code`: `INR`
- `image_url`, `image_alt`
- `available`, `active`, `featured`
- `created_at`, `updated_at`

### `package_items`

Each row belongs to one package and represents either a catalogue product or a custom component:

- `id` UUID primary key
- `package_id` required foreign key to `gift_packages`
- `component_type` `VARCHAR`: `PRODUCT` or `CUSTOM`, restricted by a database `CHECK`
- `product_id` nullable foreign key to `products`
- `custom_name` nullable; used for a component that is not a standalone catalogue product
- `description` nullable
- `customization_details` nullable; package-level instructions/configuration for this component
- `quantity` positive integer
- `display_order`
- `active` boolean; deactivation removes the component from future package contents without deleting its record
- `created_at`, `updated_at`

Constraint: `PRODUCT` requires `product_id` and null `custom_name`; `CUSTOM` requires null `product_id` and a non-blank `custom_name`. Enforce the discriminator and exactly-one rule together with a `CHECK`, for example `((component_type = 'PRODUCT' AND product_id IS NOT NULL AND custom_name IS NULL) OR (component_type = 'CUSTOM' AND product_id IS NULL AND NULLIF(BTRIM(custom_name), '') IS NOT NULL))`. `quantity` must be greater than zero. This prevents invalid or ambiguous combinations. Product and package references should not cascade-delete historical catalogue data.

### `enquiries`

One enquiry holds one reference number, one customer/delivery record, and one or more `enquiry_items`.

- `id` UUID primary key
- `reference_code` unique, server-generated, human-readable customer-facing reference
- `customer_name`, `customer_phone`, `customer_email` (email optional)
- `occasion`; optional recipient details
- Structured delivery fields: `delivery_address_line1`, nullable `delivery_address_line2`, `delivery_city`, `delivery_state`, `delivery_postal_code`, and `delivery_country_code`; plus `delivery_address_later` boolean. If false, required address fields must be present; if true, address fields may be absent.
- `requested_delivery_date` nullable
- `budget` nullable `NUMERIC(12,2)`, non-negative
- `message` and any enquiry-level notes intended for the customer, if needed
- `currency_code`: `INR`
- `known_subtotal` nullable `NUMERIC(12,2)`, the sum of calculable lines when available; informational and always labelled an estimate
- `estimated_total` nullable `NUMERIC(12,2)`; populated only when the server can calculate a complete estimate for all requested items and labelled an estimate
- `pricing_requires_quote` boolean, indicating at least one requested item has no calculable price
- `status` `VARCHAR`: `NEW`, `CONTACTED`, `CONFIRMED`, `IN_PROGRESS`, `COMPLETED`, or `CANCELLED`, restricted by a database `CHECK`
- `admin_notes`: internal only; never included in public responses
- `created_at`, `updated_at`

### `enquiry_items`

One enquiry can contain multiple selected products, gift packages, and custom items/add-ons. Each row preserves the item details as they were when submitted:

- `id` UUID primary key
- `enquiry_id` required foreign key to `enquiries`
- `item_type` `VARCHAR`: `PRODUCT`, `PACKAGE`, or `CUSTOM`, restricted by a database `CHECK`
- `product_id` nullable foreign key to `products`
- `package_id` nullable foreign key to `gift_packages`
- `item_name_snapshot` required
- `description_snapshot` nullable
- `quantity` positive integer
- `unit_price_snapshot` nullable `NUMERIC(12,2)`; non-negative, null when quote-only or otherwise not calculable
- `currency_code`: `INR`
- `customization_details` nullable
- `line_total_snapshot` nullable `NUMERIC(12,2)`; non-negative and calculated from the server-resolved unit price and quantity when possible
- `created_at`

Constraints: a `CHECK` must align `item_type` with references: `PRODUCT` requires only `product_id`; `PACKAGE` requires only `package_id`; `CUSTOM` requires neither. The check must reject unknown item types and both/neither catalogue references for the catalogue types. Enforce `line_total_snapshot IS NULL OR (unit_price_snapshot IS NOT NULL AND line_total_snapshot = unit_price_snapshot * quantity)`; alongside non-negative checks, this requires a null line total for a null unit price and exact multiplication whenever a line total is present. Do not rely on client-submitted prices or snapshots. The server resolves catalogue records, copies names/descriptions and calculates available amounts at submission. For a customer-defined custom item with no approved server-side pricing rule, leave its unit and line total null; do not accept a client price as authoritative.

### `enquiry_item_components`

Immutable snapshot of the contents of a selected package, as they existed when the enquiry was submitted. This is separate from the current `package_items`, so later catalogue or package edits cannot change historical enquiry details.

- `id` UUID primary key
- `enquiry_item_id` required foreign key to `enquiry_items`; must reference an enquiry item whose `item_type` is `PACKAGE`
- `parent_item_type` `VARCHAR`, constrained to `PACKAGE`, used in a composite foreign key to enforce the parent type
- `package_id` required UUID; matches the package selected by the parent enquiry item
- `component_type` `VARCHAR`: `PRODUCT` or `CUSTOM`, restricted by a database `CHECK`
- `product_id` nullable foreign key to `products`, retained as a provenance reference for product components; snapshot fields remain authoritative
- `source_package_item_id` required foreign key to `package_items`, for provenance; historical rendering must not depend on this mutable row
- `component_name_snapshot` required
- `component_description_snapshot` nullable
- `component_quantity_snapshot` positive integer, representing the included quantity per one package
- `customization_details_snapshot` nullable, preserving any component-level instructions/configuration
- `display_order_snapshot` integer, copied from the package component order
- `created_at`

Constraints: `PRODUCT` snapshots require `product_id`; `CUSTOM` snapshots forbid `product_id`. Both require non-blank `component_name_snapshot` and positive `component_quantity_snapshot`. Add unique keys on `enquiry_items(id, item_type, package_id)`, `package_items(id, package_id, component_type)`, and `package_items(id, package_id, component_type, product_id)`. Add composite foreign keys `(enquiry_item_id, parent_item_type, package_id)` to `enquiry_items(id, item_type, package_id)` and `(source_package_item_id, package_id, component_type)` to `package_items(id, package_id, component_type)`. This enforces that a snapshot belongs to a package enquiry item and originates from a component of the same type in that same package. For `PRODUCT` snapshots, also constrain `(source_package_item_id, package_id, component_type, product_id)` to the corresponding unique key on `package_items`, so the copied product reference matches its source. Validate transactionally that the copied name, description, quantity, customization and order match the source component at submission time. Use non-cascading delete behavior for provenance references; package-item records referenced by snapshots must never be physically deleted. Deactivate or edit catalogue/package records instead; immutable snapshot values remain complete and renderable.

## 3. Relationships

- `categories` 1-to-many `products`.
- `categories` 1-to-many `gift_packages`.
- `gift_packages` 1-to-many `package_items`.
- `products` 1-to-many `package_items` (a product can appear in many packages).
- `enquiries` 1-to-many `enquiry_items`.
- A package-type `enquiry_items` row 1-to-many `enquiry_item_components`; product/custom enquiry items have no component snapshot rows.
- `enquiry_item_components` retain copied values from package contents and are independent of later edits to `package_items`.
- An enquiry item references exactly one product or package for those item types, or neither for `CUSTOM`; it always retains its independent name/description/price snapshots.
- `users` are independent of customer enquiries; admin notes and access remain separate from public customer data.

## 4. Integrity, indexing and deletion rules

- Primary keys and all foreign keys use UUID.
- Unique constraints: user email, category slug, product slug, package slug, and enquiry reference code.
- Add indexes for catalogue filtering (`active`, `available`, category), package item lookup by package and display order, enquiry status and creation time, enquiry items by enquiry, package component snapshots by enquiry item and `display_order_snapshot`, and item references used for joins.
- Add database checks equivalent to `CHECK ((pricing_mode = 'FIXED' AND price IS NOT NULL AND price >= 0) OR (pricing_mode = 'QUOTE_ONLY' AND price IS NULL))` for both products and packages.
- Add database checks for allowed `VARCHAR` status values, non-negative prices/budgets/totals, positive quantities, valid enquiry item type/reference combinations, package-item type/product/custom-name combinations, and valid package component snapshot type/reference combinations.
- Add the `enquiry_items` line-total check: `line_total_snapshot IS NULL OR (unit_price_snapshot IS NOT NULL AND line_total_snapshot = unit_price_snapshot * quantity)`, alongside non-negative checks.
- Require non-null category foreign keys for products and packages.
- For delivery, add a check that `delivery_address_later=false` requires line 1, city, state, postal code and country code. When true, those fields may be null.
- Use foreign keys with restrictive or non-cascading delete behavior for referenced catalogue records. Package items referenced by `enquiry_item_components` must not be physically deleted. Prefer `active=false` / `available=false` over deletion.
- Treat submitted `enquiry_items` and `enquiry_item_components` snapshots as immutable: standard admin operations must not update or delete them. Enforce this with insert/select-only application database permissions or an equivalent database guard, except for explicit audited maintenance. Changes to package/product catalogues affect only new enquiries. Any future correction workflow must be explicit and audited, not a silent snapshot overwrite.
- Keep `admin_notes` out of public DTOs and endpoints.
- Consider validating that an enquiry has at least one item at the service/API boundary; ordinary row-level checks cannot enforce a child-row count.
- Keep the requested delivery date and timestamps distinct; use UTC timestamps and a date-only value for the requested date.

## 5. Pricing and workflow rules

- Catalogue fixed prices and quote-only state are controlled by admins and served by the backend.
- The client submits item references, quantities and customization, never authoritative prices.
- At enquiry creation, resolve currently active catalogue items on the server and store immutable item name, description and price snapshots. A custom item can be priced only by an explicit server-side rule; otherwise retain null price snapshots.
- All price resolution, multiplication and totals are server-controlled; client-supplied prices and totals are ignored/rejected. Calculate a line total only when the unit price is available. The database requires the line total to be null with a null unit price, and otherwise equal unit price multiplied by quantity. `known_subtotal` may represent the sum of calculable lines and must always be labelled as an estimate. `estimated_total` is available only if every line is calculable; otherwise it is null and `pricing_requires_quote` is true. Any complete total is still an estimate, never a final confirmed order amount.
- When a package is selected, copy every package component into `enquiry_item_components` in the same transaction as the enquiry and item snapshots. Snapshot the component name, description, per-package quantity, product provenance where applicable, and relevant customization. Render historical enquiry details from these snapshots, never by re-reading current package contents.
- Use one shared package-content locking protocol for both package edits and enquiry snapshot creation. Under PostgreSQL `READ COMMITTED`, an enquiry transaction locks all selected package rows with `FOR SHARE`, in ascending UUID order, before reading their active `package_items`; it then locks those child rows `FOR SHARE` in ascending UUID order and locks all referenced product rows (including directly selected products) `FOR SHARE` in ascending UUID order before resolving names, descriptions, prices and availability. Keep all locks until the enquiry and component snapshots commit. Admin package-content edits must first lock the parent package row `FOR UPDATE`, then its package-item rows, before adding, editing or deactivating contents. Product edits that can affect resolved item details, prices or availability must lock the product row `FOR UPDATE`. These locks conflict, so a snapshot sees the complete package composition and product data from one stable point rather than a mixture during concurrent edits. All paths must use the same parent-package → package-item → product lock order; sort multiple IDs consistently to reduce deadlocks. Recheck availability after acquiring locks. Do not release locks between reading contents and writing snapshots.
- A package is eligible for a new enquiry only when the package itself is active and available and every active product component references a product that is active and available. Active custom components do not have a product availability check. Deactivated package-item rows are omitted from future package contents. An inactive/unavailable product component makes the whole package unavailable for new enquiries; do not silently omit or substitute it.
- The package category and every product-component category must also be active. Public package listing/detail and enquiry submission use the same rule; deactivating a category makes its products unavailable and makes any package containing one of those products unavailable for new enquiries.
- All amounts are INR. A snapshot or estimate is informational and does not confirm acceptance, final pricing, or payment.
- New enquiries start at `NEW`. Status changes follow the admin workflow; submitting an enquiry must not mark it `CONFIRMED`.
- Internal admin notes are not customer-facing.

## 6. Migration status

The business-level decisions and physical recommendations in this design are finalized: required categories, structured delivery fields, `NUMERIC(12,2)` monetary values, `VARCHAR` statuses guarded by `CHECK` constraints, and estimate-labelled partial subtotals. V1 implements the eight approved core tables; V2 additively creates `store_settings`. Both remain subject to explicit approval before application to the real database. Development catalogue samples live separately in `db/dev-seed.sql` and are opt-in only; they are not production catalogue data.

## 7. Reference-code generation

Generate reference codes on the server from a dedicated PostgreSQL sequence, for example `CT-` followed by a zero-padded sequence value (`CT-0000012345`). PostgreSQL `nextval` allocates distinct values atomically across concurrent requests and application instances. Sequence gaps are expected after rollbacks and must not be reused. Persist the code in `enquiries.reference_code` with a `UNIQUE` constraint as a final integrity guard. Do not derive the reference from customer data, timestamps alone, or a count of existing rows; do not use the reference as an authentication secret. The UUID remains the internal entity identifier.
