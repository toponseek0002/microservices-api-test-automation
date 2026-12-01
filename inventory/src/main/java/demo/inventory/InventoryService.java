package demo.inventory;

import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static demo.inventory.InventoryController.*;

@Service
class InventoryService {
    private final JdbcTemplate db;
    private static final RowMapper<Reservation> ROW = (rs, n) -> new Reservation(
            rs.getObject("order_id", UUID.class), rs.getString("sku"),
            rs.getInt("quantity"), rs.getString("status"));
    InventoryService(JdbcTemplate db) { this.db = db; }
    Optional<Reservation> find(UUID id) {
        return db.query("SELECT * FROM reservations WHERE order_id = ?", ROW, id).stream().findFirst();
    }
    Optional<Stock> stock(String sku) {
        return db.query("SELECT sku, available FROM stock WHERE sku = ?",
                (rs, n) -> new Stock(rs.getString(1), rs.getInt(2)), sku).stream().findFirst();
    }
    @Transactional
    public Reservation reserve(UUID id, Request request) {
        db.update("INSERT INTO reservations(order_id, sku, quantity, status) VALUES (?,?,?,'PENDING') ON CONFLICT DO NOTHING",
                id, request.sku(), request.quantity());
        Reservation existing = db.queryForObject("SELECT * FROM reservations WHERE order_id = ? FOR UPDATE", ROW, id);
        if (!existing.sku().equals(request.sku()) || existing.quantity() != request.quantity()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Reservation ID already has a different payload");
        }
        if (!"PENDING".equals(existing.status())) return existing;
        // Single conditional UPDATE is atomic; competing reservations cannot make stock negative.
        int updated = db.update("UPDATE stock SET available = available - ? WHERE sku = ? AND available >= ?",
                request.quantity(), request.sku(), request.quantity());
        String decision = updated == 1 ? "RESERVED" : "REJECTED";
        db.update("UPDATE reservations SET status = ? WHERE order_id = ?", decision, id);
        return new Reservation(id, request.sku(), request.quantity(), decision);
    }
}
