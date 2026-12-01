package demo.orders;

import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import static demo.orders.OrderController.*;

@Service
class OrderService {
    private final JdbcTemplate db;
    private final RestClient inventory;
    private static final RowMapper<Order> ROW = (rs, n) -> new Order(
            rs.getObject("order_id", UUID.class), rs.getString("sku"),
            rs.getInt("quantity"), rs.getString("status"));
    record Reservation(UUID orderId, String sku, int quantity, String status) {}

    OrderService(JdbcTemplate db, @Value("${inventory.url}") String inventoryUrl) {
        this.db = db;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(3000);
        this.inventory = RestClient.builder().baseUrl(inventoryUrl).requestFactory(factory).build();
    }
    Optional<Order> find(UUID id) {
        return db.query("SELECT * FROM orders WHERE order_id = ?", ROW, id).stream().findFirst();
    }
    @Transactional
    public Order create(UUID id, Request request) {
        // A stable business ID serializes requests for the same order. No second stock deduction on replay.
        db.update("INSERT INTO orders(order_id, sku, quantity, status) VALUES (?,?,?,'PENDING') ON CONFLICT DO NOTHING",
                id, request.sku(), request.quantity());
        Order existing = db.queryForObject("SELECT * FROM orders WHERE order_id = ? FOR UPDATE", ROW, id);
        if (!OrderPolicy.matches(existing.sku(), existing.quantity(), request.sku(), request.quantity())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order ID already has a different payload");
        }
        if (!"PENDING".equals(existing.status())) return existing;
        String decision;
        try {
            Reservation result = inventory.put().uri("/reservations/{id}", id).body(request)
                    .retrieve().body(Reservation.class);
            if (result == null || !id.equals(result.orderId()) ||
                    !OrderPolicy.matches(request.sku(), request.quantity(), result.sku(), result.quantity())) {
                throw new IllegalArgumentException("Unexpected reservation response");
            }
            decision = OrderPolicy.fromReservation(result.status());
        } catch (RestClientException | IllegalArgumentException e) {
            // Local transaction rolls back. A remote commit may have happened; replay the same ID to reconcile.
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Inventory unavailable", e);
        }
        db.update("UPDATE orders SET status = ? WHERE order_id = ?", decision, id);
        return new Order(id, request.sku(), request.quantity(), decision);
    }
}
