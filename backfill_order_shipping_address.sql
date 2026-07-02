-- =====================================================================
-- Backfill: dirección de envío en órdenes anteriores al refactor
--
-- Las órdenes creadas antes del refactor no tienen snapshot de dirección
-- (shipping_address NULL). Cuando se crearon, cada cuenta tenía UNA sola
-- dirección (la migrada), así que se les asigna la dirección más antigua
-- de su cuenta, formateada igual que Address.getFormattedAddress().
--
-- Idempotente: solo toca órdenes sin snapshot. Ejecutar UNA vez.
-- =====================================================================

BEGIN;

UPDATE store_order o
SET shipping_address =
       a.address_line1
    || COALESCE(', ' || NULLIF(a.address_line2, ''), '')
    || COALESCE(', ' || NULLIF(a.district, ''), '')
    || ', ' || a.city
    || COALESCE(', ' || NULLIF(a.state_province, ''), '')
    || COALESCE(' ' || NULLIF(a.postal_code, ''), '')
    || ', ' || a.country
FROM (
    -- La dirección más antigua de cada cuenta = la migrada del modelo viejo
    SELECT DISTINCT ON (account_id) *
    FROM store_address
    ORDER BY account_id, id ASC
) a
WHERE a.account_id = o.account_id
  AND (o.shipping_address IS NULL OR o.shipping_address = '');

COMMIT;
