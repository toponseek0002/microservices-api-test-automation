package demo.orders;

public final class OrderPolicyCheck {
    private static int assertions;
    private static void check(boolean ok) {
        assertions++;
        if (!ok) throw new AssertionError("Policy assertion " + assertions + " failed");
    }
    public static void main(String[] args) {
        check("CONFIRMED".equals(OrderPolicy.fromReservation("RESERVED")));
        check("REJECTED".equals(OrderPolicy.fromReservation("REJECTED")));
        try { OrderPolicy.fromReservation("PENDING"); throw new AssertionError("Unexpected decision accepted"); }
        catch (IllegalArgumentException expected) { assertions++; }
        check(OrderPolicy.matches("DEMO-001",3,"DEMO-001",3));
        check(!OrderPolicy.matches("DEMO-001",3,"DEMO-001",4));
        check(!OrderPolicy.matches("DEMO-001",3,"OTHER",3));
        System.out.println("PASS: " + assertions + " pure Java order policy checks");
    }
}
