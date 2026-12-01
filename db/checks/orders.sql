\set ON_ERROR_STOP on
DO $$ BEGIN
  IF (SELECT count(*) FROM orders) <> 2 THEN RAISE EXCEPTION 'Expected exactly two persisted orders'; END IF;
  IF NOT EXISTS (SELECT 1 FROM orders WHERE order_id='00000000-0000-4000-8000-000000000001' AND sku='DEMO-001' AND quantity=3 AND status='CONFIRMED') THEN RAISE EXCEPTION 'Confirmed order mismatch'; END IF;
  IF NOT EXISTS (SELECT 1 FROM orders WHERE order_id='00000000-0000-4000-8000-000000000002' AND sku='DEMO-001' AND quantity=9 AND status='REJECTED') THEN RAISE EXCEPTION 'Rejected order mismatch'; END IF;
  IF EXISTS (SELECT 1 FROM orders WHERE order_id='00000000-0000-4000-8000-000000000003') THEN RAISE EXCEPTION 'Invalid order was persisted'; END IF;
END $$;
SELECT 'PASS: orders persisted with expected IDs, payloads and decisions' AS result;
SELECT order_id, sku, quantity, status FROM orders ORDER BY order_id;
