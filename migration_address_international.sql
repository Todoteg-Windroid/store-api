-- =====================================================================
-- Migración: formato de dirección internacional + múltiples direcciones
-- Ejecutar UNA VEZ en la base de datos "store" ANTES de arrancar la API.
--
-- Motivo: spring.jpa.hibernate.ddl-auto=update agrega columnas nuevas
-- pero NUNCA elimina las viejas. Las columnas street/street_number/distric
-- son NOT NULL y romperían cualquier INSERT nuevo si no se eliminan.
-- =====================================================================

BEGIN;

-- 1. Columnas nuevas (idempotente; Hibernate las crearía igual, pero
--    las necesitamos ya para poder migrar los datos)
ALTER TABLE store_address ADD COLUMN IF NOT EXISTS account_id BIGINT;
ALTER TABLE store_address ADD COLUMN IF NOT EXISTS country VARCHAR(255);
ALTER TABLE store_address ADD COLUMN IF NOT EXISTS address_line1 VARCHAR(255);
ALTER TABLE store_address ADD COLUMN IF NOT EXISTS address_line2 VARCHAR(255);
ALTER TABLE store_address ADD COLUMN IF NOT EXISTS city VARCHAR(255);
ALTER TABLE store_address ADD COLUMN IF NOT EXISTS state_province VARCHAR(255);
ALTER TABLE store_address ADD COLUMN IF NOT EXISTS postal_code VARCHAR(255);
ALTER TABLE store_address ADD COLUMN IF NOT EXISTS district VARCHAR(255);
ALTER TABLE store_address ADD COLUMN IF NOT EXISTS is_default BOOLEAN DEFAULT FALSE;

-- 2. Migrar datos existentes (nomenclatura colombiana -> internacional)
UPDATE store_address
SET address_line1 = TRIM(CONCAT(street, ' #', street_number)),
    district      = distric,
    country       = 'Colombia',
    city          = COALESCE(NULLIF(TRIM(city), ''), 'Sin especificar')
WHERE address_line1 IS NULL;

-- 3. Vincular cada dirección con su cuenta (relación invertida:
--    antes store_account.address_id -> ahora store_address.account_id)
UPDATE store_address a
SET account_id = acc.id,
    is_default = TRUE
FROM store_account acc
WHERE acc.address_id = a.id;

-- 4. Eliminar direcciones huérfanas (no referenciadas por ninguna cuenta)
DELETE FROM store_address WHERE account_id IS NULL;

-- 5. Restricciones del nuevo modelo
ALTER TABLE store_address ALTER COLUMN country SET NOT NULL;
ALTER TABLE store_address ALTER COLUMN address_line1 SET NOT NULL;
ALTER TABLE store_address ALTER COLUMN city SET NOT NULL;
ALTER TABLE store_address
    ADD CONSTRAINT fk_store_address_account
    FOREIGN KEY (account_id) REFERENCES store_account(id) ON DELETE CASCADE;

-- 6. Eliminar el modelo viejo
ALTER TABLE store_account DROP COLUMN IF EXISTS address_id;
ALTER TABLE store_address DROP COLUMN IF EXISTS street;
ALTER TABLE store_address DROP COLUMN IF EXISTS street_number;
ALTER TABLE store_address DROP COLUMN IF EXISTS distric;

-- 7. Snapshot de envío en órdenes (Hibernate también la crearía)
ALTER TABLE store_order ADD COLUMN IF NOT EXISTS shipping_address VARCHAR(500);

COMMIT;
