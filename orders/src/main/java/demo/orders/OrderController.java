package demo.orders;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/orders")
class OrderController {
    private final OrderService service;
    OrderController(OrderService service) { this.service = service; }

    record Request(@NotBlank @Size(max=64) String sku, @Min(1) @Max(1000) int quantity) {}
    record Order(UUID orderId, String sku, int quantity, String status) {}

    @PutMapping("/{id}")
    Order create(@PathVariable UUID id, @Valid @RequestBody Request request) {
        return service.create(id, request);
    }
    @GetMapping("/{id}")
    Order get(@PathVariable UUID id) {
        return service.find(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
