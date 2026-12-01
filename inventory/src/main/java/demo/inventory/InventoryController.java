package demo.inventory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
class InventoryController {
    private final InventoryService service;
    InventoryController(InventoryService service) { this.service = service; }
    record Request(@NotBlank @Size(max=64) String sku, @Min(1) @Max(1000) int quantity) {}
    record Reservation(UUID orderId, String sku, int quantity, String status) {}
    record Stock(String sku, int available) {}

    @PutMapping("/reservations/{id}")
    Reservation reserve(@PathVariable UUID id, @Valid @RequestBody Request request) {
        return service.reserve(id, request);
    }
    @GetMapping("/reservations/{id}")
    Reservation get(@PathVariable UUID id) {
        return service.find(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    @GetMapping("/stock/{sku}")
    Stock stock(@PathVariable String sku) {
        return service.stock(sku).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
