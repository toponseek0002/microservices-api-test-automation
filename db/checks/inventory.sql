\set ON_ERROR_STOP on
DO $$ BEGIN
  IF (SELECT count(*) FROM reservations) <> 2 THEN RAISE EXCEPTION 'Expected exactly two reservations'; END IF;
  IF NOT EXISTS (SELECT 1 FROM reservations WHERE order_id='00000000-0000-4000-8000-000000000001' AND sku='DEMO-001' AND quantity=3 AND status='RESERVED') THEN RAISE EXCEPTION 'Confirmed reservation mismatch'; END IF;
  IF NOT EXISTS (SELECT 1 FROM reservations WHERE order_id='00000000-0000-4000-8000-000000000002' AND sku='DEMO-001' AND quantity=9 AND status='REJECTED') THEN RAISE EXCEPTION 'Rejected reservation mismatch'; END IF;
  IF NOT EXISTS (SELECT 1 FROM stock WHERE sku='DEMO-001' AND available=7) THEN RAISE EXCEPTION 'Stock was deducted incorrectly'; END IF;
  IF EXISTS (SELECT 1 FROM reservations WHERE order_id='00000000-0000-4000-8000-000000000003') THEN RAISE EXCEPTION 'Invalid reservation was persisted'; END IF;
  IF (SELECT coalesce(sum(quantity),0) FROM reservations WHERE sku='DEMO-001' AND status='RESERVED') <> 3 THEN RAISE EXCEPTION 'Reserved quantity mismatch'; END IF;
END $$;
SELECT 'PASS: inventory reservations and remaining stock match independent expectations' AS result;
SELECT order_id, sku, quantity, status FROM reservations ORDER BY order_id;
SELECT * FROM stock ORDER BY sku;
