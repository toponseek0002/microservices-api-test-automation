package demo.orders;

/** Maps an inventory decision to an order decision. No transport or storage assumptions. */
final class OrderPolicy {
    private OrderPolicy() {}
    static String fromReservation(String decision) {
        if ("RESERVED".equals(decision)) return "CONFIRMED";
        if ("REJECTED".equals(decision)) return "REJECTED";
        throw new IllegalArgumentException("Unexpected inventory decision");
    }
    static boolean matches(String expectedSku, int expectedQuantity, String sku, int quantity) {
        return expectedSku.equals(sku) && expectedQuantity == quantity;
    }
}
