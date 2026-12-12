package lk.ousl.luxe;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final Map<String, Map<String, Object>> orders = new ConcurrentHashMap<>();
    private final RestClient restClient;

    public OrderController(@Value("${inventory.service.url:http://localhost:8080}") String inventoryUrl) {
        this.restClient = RestClient.create(inventoryUrl);
    }

    @PostMapping
    public ResponseEntity<?> createOrder(@RequestBody Map<String, String> request) {
        String sku = request.get("sku");
        String customerEmail = request.getOrDefault("customerEmail", "guest@luxeretail.com");

        if (sku == null || sku.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "sku is required"));
        }

        try {
            Map<?, ?> inventoryResponse = restClient.post()
                    .uri("/inventory/{id}/reserve", sku)
                    .retrieve()
                    .body(Map.class);

            String orderId = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            Map<String, Object> orderRecord = Map.of(
                    "orderId", orderId,
                    "sku", sku,
                    "customerEmail", customerEmail,
                    "status", "CONFIRMED",
                    "remainingStock", inventoryResponse != null ? inventoryResponse.get("remaining") : "N/A",
                    "createdAt", Instant.now().toString()
            );

            orders.put(orderId, orderRecord);
            return ResponseEntity.status(HttpStatus.CREATED).body(orderRecord);

        } catch (HttpClientErrorException.Conflict ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "sku", sku,
                    "status", "FAILED",
                    "message", "Item is sold out during flash sale"
            ));
        } catch (HttpClientErrorException.NotFound ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "sku", sku,
                    "status", "FAILED",
                    "message", "SKU not found in inventory"
            ));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "sku", sku,
                    "status", "ERROR",
                    "message", "Inventory service unreachable: " + ex.getMessage()
            ));
        }
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<?> getOrder(@PathVariable String orderId) {
        Map<String, Object> order = orders.get(orderId);
        if (order == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(order);
    }
}