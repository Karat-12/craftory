ALTER TABLE public.products
    ADD COLUMN sku VARCHAR(100),
    ADD COLUMN fulfilment_type VARCHAR(32),
    ADD COLUMN stock_quantity INTEGER,
    ADD COLUMN lead_time_days INTEGER,
    ADD COLUMN featured BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN variants JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD COLUMN personalization_options JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD COLUMN image_public_id VARCHAR(255),
    ADD COLUMN image_metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    ADD CONSTRAINT uq_products_sku UNIQUE (sku),
    ADD CONSTRAINT ck_products_fulfilment CHECK (
        fulfilment_type IS NULL OR fulfilment_type IN ('READY_STOCK', 'MADE_TO_ORDER', 'SUPPLIER_BASED')
    ),
    ADD CONSTRAINT ck_products_stock CHECK (stock_quantity IS NULL OR stock_quantity >= 0),
    ADD CONSTRAINT ck_products_lead_time CHECK (lead_time_days IS NULL OR lead_time_days >= 0);

ALTER TABLE public.products ALTER COLUMN available SET DEFAULT FALSE;

ALTER TABLE public.gift_packages
    ADD COLUMN package_tier VARCHAR(80),
    ADD COLUMN image_public_id VARCHAR(255),
    ADD COLUMN image_metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    ADD COLUMN featured_image_url TEXT;
ALTER TABLE public.gift_packages ALTER COLUMN category_id DROP NOT NULL;
ALTER TABLE public.gift_packages ALTER COLUMN available SET DEFAULT FALSE;
UPDATE public.gift_packages gp
SET package_tier = CASE LOWER(c.slug)
    WHEN 'basic' THEN 'BASIC'
    WHEN 'curated' THEN 'CURATED'
    WHEN 'premium' THEN 'PREMIUM'
END
FROM public.categories c
WHERE gp.category_id = c.id
  AND gp.package_tier IS NULL
  AND LOWER(c.slug) IN ('basic', 'curated', 'premium');
ALTER TABLE public.gift_packages
    ADD CONSTRAINT ck_gift_packages_tier CHECK (
        package_tier IS NULL OR package_tier IN ('BASIC', 'CURATED', 'PREMIUM')
    );

ALTER TABLE public.package_items
    ADD COLUMN optional BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE public.enquiries
    ADD COLUMN idempotency_key VARCHAR(128),
    ADD COLUMN accepted_amount NUMERIC(12, 2),
    ADD COLUMN customer_facing_notes TEXT,
    ADD CONSTRAINT uq_enquiries_idempotency UNIQUE (idempotency_key),
    ADD CONSTRAINT ck_enquiries_accepted_amount CHECK (accepted_amount IS NULL OR accepted_amount >= 0);

ALTER TABLE public.enquiries DROP CONSTRAINT ck_enquiries_status;
ALTER TABLE public.enquiries ADD CONSTRAINT ck_enquiries_status CHECK (
    status IN ('NEW', 'CONTACTED', 'QUOTATION_PREPARED', 'AWAITING_CUSTOMER_CONFIRMATION',
        'CONFIRMED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')
);

ALTER TABLE public.enquiry_items
    ADD COLUMN variant_snapshot JSONB NOT NULL DEFAULT '{}'::jsonb,
    ADD COLUMN personalization_snapshot JSONB NOT NULL DEFAULT '{}'::jsonb;

CREATE TABLE public.order_outbox (
    id UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    enquiry_id UUID NOT NULL REFERENCES public.enquiries(id) ON DELETE RESTRICT,
    event_type VARCHAR(80) NOT NULL,
    idempotency_key VARCHAR(160) NOT NULL UNIQUE,
    payload JSONB NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'SENDING', 'SENT', 'FAILED')),
    attempts INTEGER NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    provider_message_id VARCHAR(255),
    failure_reason VARCHAR(1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_order_outbox_pending ON public.order_outbox(status, next_attempt_at, created_at)
    WHERE status IN ('PENDING', 'FAILED');

CREATE TABLE public.quote_revisions (
    id UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    enquiry_id UUID NOT NULL REFERENCES public.enquiries(id) ON DELETE RESTRICT,
    revision_number INTEGER NOT NULL CHECK (revision_number > 0),
    amount NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    currency_code VARCHAR(3) NOT NULL DEFAULT 'INR' CHECK (currency_code = 'INR'),
    customer_facing_notes TEXT,
    decision VARCHAR(16) NOT NULL DEFAULT 'PREPARED'
        CHECK (decision IN ('PREPARED', 'SENT', 'ACCEPTED', 'REJECTED', 'SUPERSEDED')),
    decision_channel VARCHAR(16) CHECK (decision_channel IS NULL OR decision_channel IN ('PHONE', 'WHATSAPP', 'EMAIL', 'ADMIN')),
    decision_reason VARCHAR(1000),
    created_by UUID REFERENCES public.users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at TIMESTAMPTZ,
    decided_at TIMESTAMPTZ,
    CONSTRAINT uq_quote_revision UNIQUE (enquiry_id, revision_number)
);
CREATE INDEX idx_quote_revisions_enquiry ON public.quote_revisions(enquiry_id, revision_number DESC);

CREATE TABLE public.financial_entries (
    id UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    enquiry_id UUID NOT NULL REFERENCES public.enquiries(id) ON DELETE RESTRICT,
    entry_type VARCHAR(16) NOT NULL CHECK (entry_type IN ('COLLECTION', 'EXPENSE')),
    category VARCHAR(24) CHECK (category IS NULL OR category IN ('PRODUCT', 'WRAPPING', 'DELIVERY', 'ADDITIONAL', 'OTHER')),
    amount NUMERIC(12, 2) NOT NULL CHECK (amount <> 0),
    currency_code VARCHAR(3) NOT NULL DEFAULT 'INR' CHECK (currency_code = 'INR'),
    recorded_on DATE NOT NULL,
    correction_of UUID REFERENCES public.financial_entries(id) ON DELETE RESTRICT,
    reason VARCHAR(1000) NOT NULL CHECK (NULLIF(BTRIM(reason), '') IS NOT NULL),
    created_by UUID REFERENCES public.users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_financial_category CHECK (
        (entry_type = 'COLLECTION' AND category IS NULL)
        OR (entry_type = 'EXPENSE' AND category IS NOT NULL)
    )
);
CREATE INDEX idx_financial_entries_date ON public.financial_entries(recorded_on, entry_type);
CREATE INDEX idx_financial_entries_enquiry ON public.financial_entries(enquiry_id, recorded_on);

CREATE TABLE public.enquiry_request_limits (
    limit_key VARCHAR(128) PRIMARY KEY,
    window_started_at TIMESTAMPTZ NOT NULL,
    request_count INTEGER NOT NULL CHECK (request_count > 0)
);
