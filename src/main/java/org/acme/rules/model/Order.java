package org.acme.rules.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {
    private String orderId;
    private String customerId;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal finalAmount;
    private List<OrderItem> items;
    private OrderStatus status;
    private LocalDateTime orderDate;
    private String region;
    private Integer customerLoyaltyPoints;

    public void calculateFinalAmount() {
        if (finalAmount == null && totalAmount != null && discountAmount != null) {
            this.finalAmount = totalAmount.subtract(discountAmount);
        }
    }

    public void addItem(OrderItem item) {
        if (items == null) {
            items = new ArrayList<>();
        }
        items.add(item);
    }

    public enum OrderStatus {
        PENDING, VALIDATED, PROCESSING, COMPLETED, CANCELLED, REJECTED
    }
}

