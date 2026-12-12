package lk.ousl.luxe;

import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderControllerTest {

    @Test
    void rejectsMissingSku() {
        OrderController controller = new OrderController("http://localhost:8080");
        var response = controller.createOrder(Map.of());
        assertEquals(400, response.getStatusCode().value());
    }

    @Test
    void returnsNotFoundForUnknownOrder() {
        OrderController controller = new OrderController("http://localhost:8080");
        var response = controller.getOrder("ORD-UNKNOWN");
        assertEquals(404, response.getStatusCode().value());
    }
}