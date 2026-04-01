package org.acme.rules.controller;

import org.acme.rules.dto.DiscountRequest;
import org.acme.rules.model.Customer;
import org.acme.rules.model.Order;
import org.acme.rules.model.OrderItem;
import org.acme.rules.model.ValidationResult;
import org.acme.rules.service.RuleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/rules")
@RequiredArgsConstructor
public class RuleController {

    private final RuleService ruleService;

    @PostMapping("/validate")
    public ResponseEntity<ValidationResult> validateOrder(@RequestBody Order order) {
        log.info("Validating order: {}", order.getOrderId());
        ValidationResult result = ruleService.validateOrder(order);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/discount")
    public ResponseEntity<Map<String, Object>> calculateDiscount(
            @RequestBody DiscountRequest request) {
        log.info("Calculating discount for order: {}", request.getOrder().getOrderId());

        BigDecimal discount = ruleService.calculateDiscount(request.getOrder(), request.getCustomer());

        Map<String, Object> response = new HashMap<>();
        response.put("discount", discount);
        response.put("finalAmount", request.getOrder().getFinalAmount());
        response.put("orderStatus", request.getOrder().getStatus());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/process")
    public ResponseEntity<Order> processOrder(@RequestBody DiscountRequest request) {
        log.info("Processing order: {}", request.getOrder().getOrderId());
        Order processedOrder = ruleService.processOrder(request.getOrder(), request.getCustomer());
        return ResponseEntity.ok(processedOrder);
    }

    @GetMapping("/test-data")
    public ResponseEntity<DiscountRequest> getTestData() {
        // Create test order
        Order order = Order.builder()
                .orderId("ORD-" + System.currentTimeMillis())
                .totalAmount(new BigDecimal("1500.00"))
                .orderDate(LocalDateTime.now())
                .region("US")
                .customerLoyaltyPoints(500)
                .build();

        OrderItem item = OrderItem.builder()
                .productId("PROD-001")
                .productName("Laptop")
                .quantity(1)
                .unitPrice(new BigDecimal("1500.00"))
                .totalPrice(new BigDecimal("1500.00"))
                .build();
        order.addItem(item);

        // Create test customer
        Customer customer = Customer.builder()
                .customerId("CUST-001")
                .name("John Doe")
                .email("john@example.com")
                .tier(Customer.CustomerTier.GOLD)
                .loyaltyPoints(500)
                .isActive(true)
                .registrationDate(LocalDateTime.now().minusYears(2))
                .build();

        return ResponseEntity.ok(new DiscountRequest(order, customer));
    }

}
