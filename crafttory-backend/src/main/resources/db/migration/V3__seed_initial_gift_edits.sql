-- Create the initial editable Gift Edit records without commercial prices,
-- photography, availability claims, or package contents.

DO $$
DECLARE
    expected RECORD;
BEGIN
    FOR expected IN
        SELECT * FROM (VALUES
            ('Basic', 'basic'),
            ('Curated', 'curated'),
            ('Premium', 'premium')
        ) AS categories(name, slug)
    LOOP
        IF (
            SELECT COUNT(*)
            FROM public.categories c
            WHERE LOWER(c.name) = LOWER(expected.name)
        ) > 1 THEN
            RAISE EXCEPTION 'Multiple categories match initial Gift Edit category %', expected.name;
        END IF;

        IF EXISTS (
            SELECT 1 FROM public.categories c
            WHERE c.slug = expected.slug
              AND LOWER(c.name) <> LOWER(expected.name)
        ) THEN
            RAISE EXCEPTION 'Category slug % is already used by another category', expected.slug;
        END IF;

        IF EXISTS (
            SELECT 1 FROM public.categories c
            WHERE LOWER(c.name) = LOWER(expected.name)
              AND c.name <> expected.name
        ) THEN
            RAISE EXCEPTION 'Existing category label conflicts with %', expected.name;
        END IF;

        IF EXISTS (
            SELECT 1 FROM public.categories c
            WHERE c.name = expected.name AND c.active = FALSE
        ) THEN
            RAISE EXCEPTION 'Category % exists but is inactive; review it in Admin first', expected.name;
        END IF;
    END LOOP;
END;
$$;

INSERT INTO public.categories (name, slug, active, display_order)
SELECT expected.name, expected.slug, TRUE, 0
FROM (VALUES
    ('Basic', 'basic'),
    ('Curated', 'curated'),
    ('Premium', 'premium')
) AS expected(name, slug)
WHERE NOT EXISTS (
    SELECT 1 FROM public.categories c WHERE c.name = expected.name
)
ON CONFLICT (slug) DO NOTHING;

DO $$
DECLARE
    expected RECORD;
BEGIN
    FOR expected IN
        SELECT * FROM (VALUES
            ('The Thoughtful Wrap', 'the-thoughtful-wrap'),
            ('The Lovely Combination', 'the-lovely-combination'),
            ('The Signature Edit', 'the-signature-edit')
        ) AS packages(name, slug)
    LOOP
        IF EXISTS (
            SELECT 1 FROM public.gift_packages gp
            WHERE gp.slug = expected.slug AND gp.name <> expected.name
        ) THEN
            RAISE EXCEPTION 'Package slug % is already used by another package', expected.slug;
        END IF;

        IF EXISTS (
            SELECT 1 FROM public.gift_packages gp
            WHERE LOWER(gp.name) = LOWER(expected.name) AND gp.slug <> expected.slug
        ) THEN
            RAISE EXCEPTION 'Package name % already exists under another slug', expected.name;
        END IF;
    END LOOP;
END;
$$;

WITH expected(category_name, name, slug, description) AS (
    VALUES
        ('Basic', 'The Thoughtful Wrap', 'the-thoughtful-wrap',
            'A gift of the customer''s choice, beautifully wrapped.'),
        ('Curated', 'The Lovely Combination', 'the-lovely-combination',
            'A gift combined with chocolates and/or flowers, creatively arranged and wrapped.'),
        ('Premium', 'The Signature Edit', 'the-signature-edit',
            'A gift, chocolates, flowers and a handmade personalised card.')
)
INSERT INTO public.gift_packages (
    category_id, name, slug, short_description, description,
    pricing_mode, price, currency_code, image_url, image_alt,
    available, active, featured
)
SELECT
    c.id, expected.name, expected.slug, expected.description, expected.description,
    'QUOTE_ONLY', NULL, 'INR', NULL, NULL,
    FALSE, TRUE, FALSE
FROM expected
JOIN public.categories c ON c.name = expected.category_name AND c.active = TRUE
WHERE NOT EXISTS (
    SELECT 1 FROM public.gift_packages gp WHERE gp.slug = expected.slug
)
ON CONFLICT (slug) DO NOTHING;

-- package_items are intentionally not populated; contents are configured in Admin.
