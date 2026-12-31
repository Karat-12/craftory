
-- ============================================================
-- Crafttory: Local Database Permission Correction
-- ============================================================
-- Execute manually as PostgreSQL superuser.
-- Database: crafttory_db
--
-- SAFETY:
-- 1. Does not execute Flyway migrations.
-- 2. Does not delete application data.
-- 3. Requires an empty existing public.flyway_schema_history.
-- 4. Stops if the owner role or private Flyway schema already exists.
-- 5. Does not configure or change passwords.
-- ============================================================

DO $preflight$
DECLARE
    history_has_rows BOOLEAN;
BEGIN
    IF current_database() <> 'crafttory_db' THEN
        RAISE EXCEPTION
            'Connect to crafttory_db before running this script';
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_roles
        WHERE rolname = 'crafttory_app'
          AND rolcanlogin
    ) THEN
        RAISE EXCEPTION
            'crafttory_app does not exist or cannot log in';
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_roles
        WHERE rolname = 'crafttory_migrator'
          AND rolcanlogin
    ) THEN
        RAISE EXCEPTION
            'crafttory_migrator does not exist or cannot log in';
    END IF;

    IF EXISTS (
        SELECT 1 FROM pg_roles
        WHERE rolname = 'crafttory_db_owner'
    ) THEN
        RAISE EXCEPTION
            'crafttory_db_owner already exists; inspect it first';
    END IF;

    IF EXISTS (
        SELECT 1 FROM pg_namespace
        WHERE nspname = 'crafttory_flyway'
    ) THEN
        RAISE EXCEPTION
            'crafttory_flyway already exists; inspect it first';
    END IF;

    IF to_regclass('public.flyway_schema_history') IS NOT NULL THEN
        EXECUTE
            'SELECT EXISTS (
                SELECT 1 FROM public.flyway_schema_history
            )'
        INTO history_has_rows;

        IF history_has_rows THEN
            RAISE EXCEPTION
                'Flyway history is not empty; stop and review migration history';
        END IF;
    END IF;
END
$preflight$;


-- ============================================================
-- 1. Database ownership
-- ============================================================

CREATE ROLE crafttory_db_owner NOLOGIN;

ALTER DATABASE crafttory_db
    OWNER TO crafttory_db_owner;

ALTER SCHEMA public
    OWNER TO crafttory_db_owner;


-- ============================================================
-- 2. Database-level permissions
-- ============================================================

REVOKE CREATE ON DATABASE crafttory_db
    FROM crafttory_app;

GRANT CONNECT ON DATABASE crafttory_db
    TO crafttory_app;

GRANT CONNECT ON DATABASE crafttory_db
    TO crafttory_migrator;


-- ============================================================
-- 3. Public schema permissions
-- ============================================================

REVOKE CREATE ON SCHEMA public
    FROM crafttory_app;

GRANT USAGE ON SCHEMA public
    TO crafttory_app;

GRANT USAGE, CREATE ON SCHEMA public
    TO crafttory_migrator;


-- ============================================================
-- 4. Private Flyway metadata schema
-- ============================================================

CREATE SCHEMA crafttory_flyway
    AUTHORIZATION crafttory_migrator;

REVOKE ALL ON SCHEMA crafttory_flyway
    FROM PUBLIC, crafttory_app;

GRANT USAGE, CREATE ON SCHEMA crafttory_flyway
    TO crafttory_migrator;


-- ============================================================
-- 5. Default privileges for future application objects
-- ============================================================

-- Remove broad default privileges first.

ALTER DEFAULT PRIVILEGES
    FOR ROLE crafttory_migrator
    REVOKE ALL ON TABLES FROM crafttory_app;

ALTER DEFAULT PRIVILEGES
    FOR ROLE crafttory_migrator
    REVOKE ALL ON SEQUENCES FROM crafttory_app;


-- Grant runtime access only to application tables in public.

ALTER DEFAULT PRIVILEGES
    FOR ROLE crafttory_migrator
    IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE
    ON TABLES TO crafttory_app;

ALTER DEFAULT PRIVILEGES
    FOR ROLE crafttory_migrator
    IN SCHEMA public
    GRANT USAGE, SELECT
    ON SEQUENCES TO crafttory_app;


-- Explicitly prevent runtime access to future Flyway metadata.

ALTER DEFAULT PRIVILEGES
    FOR ROLE crafttory_migrator
    IN SCHEMA crafttory_flyway
    REVOKE ALL ON TABLES FROM crafttory_app;

ALTER DEFAULT PRIVILEGES
    FOR ROLE crafttory_migrator
    IN SCHEMA crafttory_flyway
    REVOKE ALL ON SEQUENCES FROM crafttory_app;


-- ============================================================
-- 6. Existing public application objects
-- ============================================================

GRANT SELECT, INSERT, UPDATE, DELETE
    ON ALL TABLES IN SCHEMA public
    TO crafttory_app;

GRANT USAGE, SELECT
    ON ALL SEQUENCES IN SCHEMA public
    TO crafttory_app;


-- ============================================================
-- 7. Protect existing Flyway history table
-- ============================================================

DO $metadata_acl$
BEGIN
    IF to_regclass('public.flyway_schema_history') IS NOT NULL THEN

        REVOKE ALL PRIVILEGES
            ON TABLE public.flyway_schema_history
            FROM crafttory_app;

    END IF;
END
$metadata_acl$;


-- ============================================================
-- 8. Final verification
-- ============================================================

SELECT
    rolname,
    rolcanlogin,
    rolsuper,
    rolcreatedb,
    rolcreaterole
FROM pg_roles
WHERE rolname IN (
    'crafttory_app',
    'crafttory_migrator',
    'crafttory_db_owner'
)
ORDER BY rolname;


SELECT
    nspname AS schema_name,
    pg_get_userbyid(nspowner) AS schema_owner,
    has_schema_privilege(
        'crafttory_app', nspname, 'USAGE'
    ) AS app_usage,
    has_schema_privilege(
        'crafttory_app', nspname, 'CREATE'
    ) AS app_create,
    has_schema_privilege(
        'crafttory_migrator', nspname, 'USAGE'
    ) AS migrator_usage,
    has_schema_privilege(
        'crafttory_migrator', nspname, 'CREATE'
    ) AS migrator_create
FROM pg_namespace
WHERE nspname IN ('public', 'crafttory_flyway')
ORDER BY nspname;


SELECT
    datname,
    pg_get_userbyid(datdba) AS database_owner
FROM pg_database
WHERE datname = 'crafttory_db';

-- ============================================================
-- END
-- ============================================================
