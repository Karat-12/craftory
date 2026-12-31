CREATE TABLE public.store_settings (
    id UUID PRIMARY KEY DEFAULT pg_catalog.gen_random_uuid(),
    singleton_key SMALLINT NOT NULL DEFAULT 1 UNIQUE CHECK (singleton_key = 1),
    display_name VARCHAR(160) NOT NULL
        CHECK (NULLIF(BTRIM(display_name), '') IS NOT NULL),
    contact_email VARCHAR(320) NOT NULL
        CHECK (NULLIF(BTRIM(contact_email), '') IS NOT NULL),
    contact_phone VARCHAR(40),
    instagram_url TEXT,
    facebook_url TEXT,
    website_url TEXT,
    updated_by UUID,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_store_settings_updated_by
        FOREIGN KEY (updated_by) REFERENCES public.users (id) ON DELETE SET NULL
);

COMMENT ON TABLE public.store_settings IS
    'Singleton of public store identity and contact settings; contains no credentials or integration secrets.';

INSERT INTO public.store_settings (
    singleton_key, display_name, contact_email
) VALUES (
    1, 'Crafttory', 'karthikagrawal05@gmail.com'
);
