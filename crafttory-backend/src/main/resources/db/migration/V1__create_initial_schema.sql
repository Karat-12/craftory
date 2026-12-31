-- Crafttory initial PostgreSQL schema.
-- UUID defaults use gen_random_uuid(), available in PostgreSQL 13+.

CREATE SEQUENCE public.enquiry_reference_seq
    AS BIGINT
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    NO CYCLE;

CREATE FUNCTION public.generate_enquiry_reference_code()
RETURNS VARCHAR(32)
LANGUAGE plpgsql
SET search_path = pg_catalog, public
AS $$
DECLARE
    sequence_value TEXT;
BEGIN
    sequence_value := nextval('public.enquiry_reference_seq'::regclass)::TEXT;
    RETURN 'CT-' || lpad(sequence_value, GREATEST(10, length(sequence_value)), '0');
END;
$$;

COMMENT ON SEQUENCE public.enquiry_reference_seq IS
    'Atomic, non-cycling allocator for human-readable enquiry references. Gaps are expected.';
COMMENT ON FUNCTION public.generate_enquiry_reference_code() IS
    'Generates CT- followed by a zero-padded sequence value; never derives a reference from row counts or customer data.';

CREATE TABLE public.users (
    id UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    name VARCHAR(160) NOT NULL CHECK (NULLIF(BTRIM(name), '') IS NOT NULL),
    email VARCHAR(320) NOT NULL UNIQUE CHECK (NULLIF(BTRIM(email), '') IS NOT NULL),
    password_hash VARCHAR(255) NOT NULL CHECK (NULLIF(BTRIM(password_hash), '') IS NOT NULL),
    role VARCHAR(32) NOT NULL DEFAULT 'ADMIN' CHECK (role = 'ADMIN'),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE public.categories (
    id UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    name VARCHAR(160) NOT NULL CHECK (NULLIF(BTRIM(name), '') IS NOT NULL),
    slug VARCHAR(180) NOT NULL UNIQUE CHECK (NULLIF(BTRIM(slug), '') IS NOT NULL),
    description TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INTEGER NOT NULL DEFAULT 0 CHECK (display_order >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE public.products (
    id UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    category_id UUID NOT NULL,
    name VARCHAR(200) NOT NULL CHECK (NULLIF(BTRIM(name), '') IS NOT NULL),
    slug VARCHAR(220) NOT NULL UNIQUE CHECK (NULLIF(BTRIM(slug), '') IS NOT NULL),
    short_description VARCHAR(500),
    description TEXT,
    pricing_mode VARCHAR(20) NOT NULL,
    price NUMERIC(12, 2),
    currency_code VARCHAR(3) NOT NULL DEFAULT 'INR' CHECK (currency_code = 'INR'),
    image_url TEXT,
    image_alt VARCHAR(500),
    available BOOLEAN NOT NULL DEFAULT TRUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_products_category
        FOREIGN KEY (category_id) REFERENCES public.categories (id) ON DELETE RESTRICT,
    CONSTRAINT ck_products_pricing
        CHECK (
            (pricing_mode = 'FIXED' AND price IS NOT NULL AND price >= 0)
            OR (pricing_mode = 'QUOTE_ONLY' AND price IS NULL)
        )
);

CREATE TABLE public.gift_packages (
    id UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    category_id UUID NOT NULL,
    name VARCHAR(200) NOT NULL CHECK (NULLIF(BTRIM(name), '') IS NOT NULL),
    slug VARCHAR(220) NOT NULL UNIQUE CHECK (NULLIF(BTRIM(slug), '') IS NOT NULL),
    short_description VARCHAR(500),
    description TEXT,
    pricing_mode VARCHAR(20) NOT NULL,
    price NUMERIC(12, 2),
    currency_code VARCHAR(3) NOT NULL DEFAULT 'INR' CHECK (currency_code = 'INR'),
    image_url TEXT,
    image_alt VARCHAR(500),
    available BOOLEAN NOT NULL DEFAULT TRUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_gift_packages_category
        FOREIGN KEY (category_id) REFERENCES public.categories (id) ON DELETE RESTRICT,
    CONSTRAINT ck_gift_packages_pricing
        CHECK (
            (pricing_mode = 'FIXED' AND price IS NOT NULL AND price >= 0)
            OR (pricing_mode = 'QUOTE_ONLY' AND price IS NULL)
        )
);

CREATE TABLE public.package_items (
    id UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    package_id UUID NOT NULL,
    component_type VARCHAR(20) NOT NULL,
    product_id UUID,
    custom_name VARCHAR(200),
    description TEXT,
    customization_details TEXT,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    display_order INTEGER NOT NULL DEFAULT 0 CHECK (display_order >= 0),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_package_items_package
        FOREIGN KEY (package_id) REFERENCES public.gift_packages (id) ON DELETE RESTRICT,
    CONSTRAINT fk_package_items_product
        FOREIGN KEY (product_id) REFERENCES public.products (id) ON DELETE RESTRICT,
    CONSTRAINT ck_package_items_component
        CHECK (
            (component_type = 'PRODUCT' AND product_id IS NOT NULL AND custom_name IS NULL)
            OR (
                component_type = 'CUSTOM'
                AND product_id IS NULL
                AND NULLIF(BTRIM(custom_name), '') IS NOT NULL
            )
        ),
    CONSTRAINT uq_package_items_id_package_type
        UNIQUE (id, package_id, component_type),
    CONSTRAINT uq_package_items_id_package_type_product
        UNIQUE (id, package_id, component_type, product_id)
);

CREATE TABLE public.enquiries (
    id UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    reference_code VARCHAR(32) NOT NULL DEFAULT public.generate_enquiry_reference_code(),
    customer_name VARCHAR(200) NOT NULL CHECK (NULLIF(BTRIM(customer_name), '') IS NOT NULL),
    customer_phone VARCHAR(40) NOT NULL CHECK (NULLIF(BTRIM(customer_phone), '') IS NOT NULL),
    customer_email VARCHAR(320),
    occasion VARCHAR(160),
    recipient_name VARCHAR(200),
    recipient_phone VARCHAR(40),
    delivery_address_line1 VARCHAR(300),
    delivery_address_line2 VARCHAR(300),
    delivery_city VARCHAR(160),
    delivery_state VARCHAR(160),
    delivery_postal_code VARCHAR(32),
    delivery_country_code VARCHAR(2),
    delivery_address_later BOOLEAN NOT NULL DEFAULT FALSE,
    requested_delivery_date DATE,
    budget NUMERIC(12, 2) CHECK (budget IS NULL OR budget >= 0),
    message TEXT,
    currency_code VARCHAR(3) NOT NULL DEFAULT 'INR' CHECK (currency_code = 'INR'),
    known_subtotal NUMERIC(12, 2) CHECK (known_subtotal IS NULL OR known_subtotal >= 0),
    estimated_total NUMERIC(12, 2) CHECK (estimated_total IS NULL OR estimated_total >= 0),
    pricing_requires_quote BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(32) NOT NULL DEFAULT 'NEW',
    admin_notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_enquiries_reference_code UNIQUE (reference_code),
    CONSTRAINT ck_enquiries_reference_code
        CHECK (reference_code ~ '^CT-[0-9]{10,}$'),
    CONSTRAINT ck_enquiries_delivery_address
        CHECK (
            delivery_address_later
            OR (
                NULLIF(BTRIM(delivery_address_line1), '') IS NOT NULL
                AND NULLIF(BTRIM(delivery_city), '') IS NOT NULL
                AND NULLIF(BTRIM(delivery_state), '') IS NOT NULL
                AND NULLIF(BTRIM(delivery_postal_code), '') IS NOT NULL
                AND delivery_country_code IS NOT NULL
                AND delivery_country_code ~ '^[A-Z]{2}$'
            )
        ),
    CONSTRAINT ck_enquiries_delivery_country_code
        CHECK (
            delivery_country_code IS NULL
            OR delivery_country_code ~ '^[A-Z]{2}$'
        ),
    CONSTRAINT ck_enquiries_pricing_summary
        CHECK (NOT pricing_requires_quote OR estimated_total IS NULL),
    CONSTRAINT ck_enquiries_status
        CHECK (
            status IN (
                'NEW',
                'CONTACTED',
                'CONFIRMED',
                'IN_PROGRESS',
                'COMPLETED',
                'CANCELLED'
            )
        )
);

CREATE TABLE public.enquiry_items (
    id UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    enquiry_id UUID NOT NULL,
    item_type VARCHAR(20) NOT NULL,
    product_id UUID,
    package_id UUID,
    item_name_snapshot VARCHAR(200) NOT NULL
        CHECK (NULLIF(BTRIM(item_name_snapshot), '') IS NOT NULL),
    description_snapshot TEXT,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_price_snapshot NUMERIC(12, 2)
        CHECK (unit_price_snapshot IS NULL OR unit_price_snapshot >= 0),
    currency_code VARCHAR(3) NOT NULL DEFAULT 'INR' CHECK (currency_code = 'INR'),
    customization_details TEXT,
    line_total_snapshot NUMERIC(12, 2)
        CHECK (line_total_snapshot IS NULL OR line_total_snapshot >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_enquiry_items_enquiry
        FOREIGN KEY (enquiry_id) REFERENCES public.enquiries (id) ON DELETE RESTRICT,
    CONSTRAINT fk_enquiry_items_product
        FOREIGN KEY (product_id) REFERENCES public.products (id) ON DELETE RESTRICT,
    CONSTRAINT fk_enquiry_items_package
        FOREIGN KEY (package_id) REFERENCES public.gift_packages (id) ON DELETE RESTRICT,
    CONSTRAINT ck_enquiry_items_type_reference
        CHECK (
            (item_type = 'PRODUCT' AND product_id IS NOT NULL AND package_id IS NULL)
            OR (item_type = 'PACKAGE' AND product_id IS NULL AND package_id IS NOT NULL)
            OR (item_type = 'CUSTOM' AND product_id IS NULL AND package_id IS NULL)
        ),
    CONSTRAINT ck_enquiry_items_line_total
        CHECK (
            (unit_price_snapshot IS NULL AND line_total_snapshot IS NULL)
            OR (
                unit_price_snapshot IS NOT NULL
                AND line_total_snapshot IS NOT NULL
                AND line_total_snapshot = unit_price_snapshot * quantity
            )
        ),
    CONSTRAINT uq_enquiry_items_id_type_package
        UNIQUE (id, item_type, package_id)
);

CREATE TABLE public.enquiry_item_components (
    id UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    enquiry_item_id UUID NOT NULL,
    parent_item_type VARCHAR(20) NOT NULL DEFAULT 'PACKAGE',
    package_id UUID NOT NULL,
    component_type VARCHAR(20) NOT NULL,
    product_id UUID,
    source_package_item_id UUID NOT NULL,
    component_name_snapshot VARCHAR(200) NOT NULL
        CHECK (NULLIF(BTRIM(component_name_snapshot), '') IS NOT NULL),
    component_description_snapshot TEXT,
    component_quantity_snapshot INTEGER NOT NULL CHECK (component_quantity_snapshot > 0),
    customization_details_snapshot TEXT,
    display_order_snapshot INTEGER NOT NULL CHECK (display_order_snapshot >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_enquiry_item_components_parent_type
        CHECK (parent_item_type = 'PACKAGE'),
    CONSTRAINT ck_enquiry_item_components_type_product
        CHECK (
            (component_type = 'PRODUCT' AND product_id IS NOT NULL)
            OR (component_type = 'CUSTOM' AND product_id IS NULL)
        ),
    CONSTRAINT fk_enquiry_item_components_parent
        FOREIGN KEY (enquiry_item_id, parent_item_type, package_id)
        REFERENCES public.enquiry_items (id, item_type, package_id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_enquiry_item_components_product
        FOREIGN KEY (product_id) REFERENCES public.products (id) ON DELETE RESTRICT,
    CONSTRAINT fk_enquiry_item_components_source
        FOREIGN KEY (source_package_item_id, package_id, component_type)
        REFERENCES public.package_items (id, package_id, component_type)
        ON DELETE RESTRICT,
    CONSTRAINT fk_enquiry_item_components_source_product
        FOREIGN KEY (source_package_item_id, package_id, component_type, product_id)
        REFERENCES public.package_items (id, package_id, component_type, product_id)
        ON DELETE RESTRICT
);

COMMENT ON TABLE public.package_items IS
    'Current package composition. Package edits must lock the parent gift_packages row FOR UPDATE before changing child rows.';
COMMENT ON TABLE public.enquiry_item_components IS
    'Immutable package-content snapshots. FKs verify the parent is a PACKAGE item, package IDs match, and component type matches the source; PRODUCT snapshots additionally verify the exact source product ID. Snapshot name, description, quantity, customization, and display order must be copied and validated transactionally by the application because they are historical values, not mutable-source joins.';
COMMENT ON TABLE public.enquiry_items IS
    'Immutable submitted item snapshots. For concurrent package snapshot creation, follow the READ COMMITTED row-lock protocol documented in docs/database-design.md.';
COMMENT ON COLUMN public.enquiries.known_subtotal IS
    'Informational partial subtotal only; API responses must label it as an estimate.';
COMMENT ON COLUMN public.enquiries.estimated_total IS
    'Informational complete estimate, not a confirmed order amount.';
COMMENT ON COLUMN public.users.updated_at IS
    'Application-managed; the application must set this on every update. No database update trigger is installed.';
COMMENT ON COLUMN public.categories.updated_at IS
    'Application-managed; the application must set this on every update. No database update trigger is installed.';
COMMENT ON COLUMN public.products.updated_at IS
    'Application-managed; the application must set this on every update. No database update trigger is installed.';
COMMENT ON COLUMN public.gift_packages.updated_at IS
    'Application-managed; the application must set this on every update. No database update trigger is installed.';
COMMENT ON COLUMN public.package_items.updated_at IS
    'Application-managed; the application must set this on every update. No database update trigger is installed.';
COMMENT ON COLUMN public.enquiries.updated_at IS
    'Application-managed; the application must set this on every update. No database update trigger is installed.';

CREATE INDEX idx_categories_active_order
    ON public.categories (display_order, id)
    WHERE active;

CREATE INDEX idx_products_category_active_available
    ON public.products (category_id, active, available, id);

CREATE INDEX idx_gift_packages_category_active_available
    ON public.gift_packages (category_id, active, available, id);

CREATE INDEX idx_package_items_package_order_active
    ON public.package_items (package_id, active, display_order, id);

CREATE INDEX idx_package_items_product
    ON public.package_items (product_id)
    WHERE product_id IS NOT NULL;

CREATE INDEX idx_enquiries_status_created
    ON public.enquiries (status, created_at DESC);

CREATE INDEX idx_enquiries_created
    ON public.enquiries (created_at DESC);

CREATE INDEX idx_enquiry_items_enquiry
    ON public.enquiry_items (enquiry_id, created_at);

CREATE INDEX idx_enquiry_items_product
    ON public.enquiry_items (product_id)
    WHERE product_id IS NOT NULL;

CREATE INDEX idx_enquiry_items_package
    ON public.enquiry_items (package_id)
    WHERE package_id IS NOT NULL;

CREATE INDEX idx_enquiry_item_components_parent_order
    ON public.enquiry_item_components (enquiry_item_id, display_order_snapshot, id);

CREATE INDEX idx_enquiry_item_components_source
    ON public.enquiry_item_components (source_package_item_id);

CREATE INDEX idx_enquiry_item_components_product
    ON public.enquiry_item_components (product_id)
    WHERE product_id IS NOT NULL;

CREATE FUNCTION public.reject_enquiry_snapshot_mutation()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'Rows in %.% are immutable after submission', TG_TABLE_SCHEMA, TG_TABLE_NAME
        USING ERRCODE = '55000';
END;
$$;

COMMENT ON FUNCTION public.reject_enquiry_snapshot_mutation() IS
    'Blocks ordinary UPDATE, DELETE and TRUNCATE operations on submitted enquiry snapshot tables. The runtime role must not own these tables and must not have privileges to alter, disable, or drop their triggers.';

CREATE TRIGGER trg_enquiry_items_immutable
    BEFORE UPDATE OR DELETE ON public.enquiry_items
    FOR EACH ROW
    EXECUTE FUNCTION public.reject_enquiry_snapshot_mutation();

CREATE TRIGGER trg_enquiry_items_no_truncate
    BEFORE TRUNCATE ON public.enquiry_items
    FOR EACH STATEMENT
    EXECUTE FUNCTION public.reject_enquiry_snapshot_mutation();

CREATE TRIGGER trg_enquiry_item_components_immutable
    BEFORE UPDATE OR DELETE ON public.enquiry_item_components
    FOR EACH ROW
    EXECUTE FUNCTION public.reject_enquiry_snapshot_mutation();

CREATE TRIGGER trg_enquiry_item_components_no_truncate
    BEFORE TRUNCATE ON public.enquiry_item_components
    FOR EACH STATEMENT
    EXECUTE FUNCTION public.reject_enquiry_snapshot_mutation();

-- PostgreSQL table owners and superusers can alter or disable triggers. Deploy
-- with a runtime role that is not the table owner and has no DDL/ALTER privilege.
-- The current Spring configuration uses DB_USERNAME for both the datasource and
-- Flyway. Provision separate migration-owner/runtime roles and configure Flyway
-- with the owner credentials before relying on role separation; this migration
-- does not create roles, passwords, or an unaudited trigger bypass.
