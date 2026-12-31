-- Illustrative local-development catalogue only. All names are marked DEMO ONLY
-- and the fixed prices are placeholders, not approved Crafttory prices.
-- This guard makes accidental use against any other database fail before inserts.
DO $crafttory_dev_seed_guard$
BEGIN
    IF current_database() <> 'crafttory_dev_db' THEN
        RAISE EXCEPTION 'Demo seed is restricted to crafttory_dev_db; current database is %',
            current_database();
    END IF;
END;
$crafttory_dev_seed_guard$;

INSERT INTO public.categories (id, name, slug, description, active, display_order)
VALUES
    ('10000000-0000-4000-8000-000000000001', 'DEMO ONLY — Keepsakes', 'demo-keepsakes',
     'Illustrative development data; replace before any production use.', TRUE, 10),
    ('10000000-0000-4000-8000-000000000002', 'DEMO ONLY — Little extras', 'demo-little-extras',
     'Illustrative development data; replace before any production use.', TRUE, 20)
ON CONFLICT (id) DO NOTHING;

INSERT INTO public.products (
    id, category_id, name, slug, short_description, description,
    pricing_mode, price, currency_code, image_url, image_alt, available, active
)
VALUES
    ('20000000-0000-4000-8000-000000000001',
     '10000000-0000-4000-8000-000000000001',
     'DEMO ONLY — Keepsake box', 'demo-keepsake-box',
     'A sample catalogue item for local development.',
     'Placeholder content for demonstrating product details and enquiry snapshots.',
     'FIXED', 850.00, 'INR', NULL, NULL, TRUE, TRUE),
    ('20000000-0000-4000-8000-000000000002',
     '10000000-0000-4000-8000-000000000002',
     'DEMO ONLY — Cocoa truffle selection', 'demo-cocoa-truffles',
     'A sample quote-only catalogue item.',
     'Placeholder content for testing quote-only pricing and package composition.',
     'QUOTE_ONLY', NULL, 'INR', NULL, NULL, TRUE, TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO public.gift_packages (
    id, category_id, name, slug, short_description, description,
    pricing_mode, price, currency_code, image_url, image_alt, available, active, featured
)
VALUES (
    '30000000-0000-4000-8000-000000000001',
    '10000000-0000-4000-8000-000000000001',
    'DEMO ONLY — A little celebration', 'demo-little-celebration',
    'A sample curated package for local development.',
    'Placeholder package for testing product and custom component snapshots.',
    'FIXED', 1450.00, 'INR', NULL, NULL, TRUE, TRUE, TRUE
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO public.package_items (
    id, package_id, component_type, product_id, custom_name, description,
    customization_details, quantity, display_order, active
)
VALUES
    ('40000000-0000-4000-8000-000000000001',
     '30000000-0000-4000-8000-000000000001',
     'PRODUCT', '20000000-0000-4000-8000-000000000001', NULL,
     'A sample keepsake included in the demo package.', NULL, 1, 0, TRUE),
    ('40000000-0000-4000-8000-000000000002',
     '30000000-0000-4000-8000-000000000001',
     'PRODUCT', '20000000-0000-4000-8000-000000000002', NULL,
     'A sample treat included in the demo package.', 'Packaged with care.', 1, 1, TRUE),
    ('40000000-0000-4000-8000-000000000003',
     '30000000-0000-4000-8000-000000000001',
     'CUSTOM', NULL, 'DEMO ONLY — Handwritten card',
     'A custom package component, not a standalone catalogue product.',
     'Development placeholder for testing personalisation.', 1, 2, TRUE)
ON CONFLICT (id) DO NOTHING;
