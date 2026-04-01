package org.acme.rules;

import org.acme.rules.model.*;
import org.acme.rules.service.RuleService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;


@Slf4j
@SpringBootTest
class RuleServiceTest {

    @Autowired
    private RuleService ruleService;

    private Order testOrder;
    private Customer testCustomer;

    @BeforeEach
    void setUp() {
        // Create test order with items
        testOrder = Order.builder()
                .orderId("TEST-001")
                .totalAmount(new BigDecimal("1500.00"))
                .orderDate(LocalDateTime.now())
                .region("US")
                .customerLoyaltyPoints(500)
                .build();

        List<OrderItem> items = new ArrayList<>();
        OrderItem item = OrderItem.builder()
                .productId("PROD-001")
                .productName("Test Product")
                .quantity(2)
                .unitPrice(new BigDecimal("750.00"))
                .totalPrice(new BigDecimal("1500.00"))
                .build();
        items.add(item);
        testOrder.setItems(items);

        // Create test customer
        testCustomer = Customer.builder()
                .customerId("CUST-001")
                .name("Test User")
                .tier(Customer.CustomerTier.GOLD)
                .loyaltyPoints(500)
                .isActive(true)
                .registrationDate(LocalDateTime.now().minusYears(1))
                .build();
    }

    @Test
    void testValidateOrder() {
        ValidationResult result = ruleService.validateOrder(testOrder);

        assertNotNull(result, "Validation result should not be null");
        assertFalse(result.hasErrors(), "Valid order should have no errors");
        assertEquals(Order.OrderStatus.VALIDATED, testOrder.getStatus());

        log.info("Validation result: errors={}, warnings={}",
                result.getErrors(), result.getWarnings());
    }

    @Test
    void testCalculateDiscount() {
        BigDecimal discount = ruleService.calculateDiscount(testOrder, testCustomer);

        assertNotNull(discount, "Discount should not be null");
        BigDecimal expectedDiscount = new BigDecimal("225.00"); // 15% of 1500
        assertEquals(0, discount.compareTo(expectedDiscount),
                "Gold tier should get 15% discount");
        assertNotNull(testOrder.getFinalAmount(), "Final amount should be set");

        log.info("Discount calculated: {}, Final amount: {}", discount, testOrder.getFinalAmount());
    }

    @Test
    void testProcessOrder() {
        Order processedOrder = ruleService.processOrder(testOrder, testCustomer);

        assertNotNull(processedOrder, "Processed order should not be null");
        assertNotEquals(Order.OrderStatus.REJECTED, processedOrder.getStatus(),
                "Order should not be rejected");
        assertNotNull(processedOrder.getDiscountAmount(), "Discount amount should be set");
        assertNotNull(processedOrder.getFinalAmount(), "Final amount should be set");

        log.info("Processed order - Status: {}, Discount: {}, Final: {}",
                processedOrder.getStatus(),
                processedOrder.getDiscountAmount(),
                processedOrder.getFinalAmount());
    }

    @Test
    void testInvalidOrderWithNoItems() {
        testOrder.setItems(new ArrayList<>()); // Empty items list

        ValidationResult result = ruleService.validateOrder(testOrder);

        assertNotNull(result, "Validation result should not be null");
        assertTrue(result.hasErrors(), "Order with no items should have errors");
        assertEquals(Order.OrderStatus.REJECTED, testOrder.getStatus());
        assertTrue(result.getErrors().stream()
                        .anyMatch(error -> error.contains("must have at least one item")),
                "Should have item validation error");
    }

    @Test
    void testHighValueOrder() {
        // Test with high value order - over $2000 to trigger additional discount
        testOrder.setTotalAmount(new BigDecimal("2500.00"));
        testOrder.getItems().clear();

        OrderItem highValueItem = OrderItem.builder()
                .productId("PROD-002")
                .productName("Premium Laptop")
                .quantity(1)
                .unitPrice(new BigDecimal("2500.00"))
                .totalPrice(new BigDecimal("2500.00"))
                .build();
        testOrder.addItem(highValueItem);

        BigDecimal discount = ruleService.calculateDiscount(testOrder, testCustomer);

        // Gold (15% of 2500 = 375) + High Value (5% of 2500 = 125) = 500
        BigDecimal expectedDiscount = new BigDecimal("500.00");
        assertEquals(0, discount.compareTo(expectedDiscount),
                "Should get additional high value discount");
        assertEquals(0, testOrder.getFinalAmount().compareTo(new BigDecimal("2000.00")));

        log.info("High value order - Discount: {}, Final: {}", discount, testOrder.getFinalAmount());
    }

    @Test
    void testOrderWithoutAdditionalDiscount() {
        // Test with order exactly $2000 - should NOT get additional discount
        testOrder.setTotalAmount(new BigDecimal("2000.00"));
        testOrder.getItems().clear();

        OrderItem item = OrderItem.builder()
                .productId("PROD-003")
                .productName("Medium Laptop")
                .quantity(1)
                .unitPrice(new BigDecimal("2000.00"))
                .totalPrice(new BigDecimal("2000.00"))
                .build();
        testOrder.addItem(item);

        BigDecimal discount = ruleService.calculateDiscount(testOrder, testCustomer);

        // Gold (15% of 2000 = 300) only - no additional discount
        BigDecimal expectedDiscount = new BigDecimal("300.00");
        assertEquals(0, discount.compareTo(expectedDiscount),
                "Should NOT get additional discount for $2000 order");

        log.info("$2000 order - Discount: {}, Final: {}", discount, testOrder.getFinalAmount());
    }
}