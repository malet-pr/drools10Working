package org.acme.rules.dto;

import lombok.Data;
import org.acme.rules.model.Customer;
import org.acme.rules.model.Order;

@Data
public class DiscountRequest {
    private Order order;
    private Customer customer;

    public DiscountRequest() {}

    public DiscountRequest(Order order, Customer customer) {
        this.order = order;
        this.customer = customer;
    }
}