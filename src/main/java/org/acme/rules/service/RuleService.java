package org.acme.rules.service;

import org.acme.rules.model.Customer;
import org.acme.rules.model.Order;
import org.acme.rules.model.ValidationResult;
import lombok.extern.slf4j.Slf4j;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class RuleService {

    private final KieContainer kieContainer;

    public RuleService(KieContainer kieContainer) {
        this.kieContainer = kieContainer;
        log.info("RuleService initialized with KieContainer (executable model)");
    }

    /**
     * Process order validation using DRL rules
     */
    public ValidationResult validateOrder(Order order) {
        try (KieSession kieSession = kieContainer.newKieSession()) {
            ValidationResult result = new ValidationResult();

            try {
                log.debug("Validating order: {}", order);

                // Insert facts into working memory
                kieSession.insert(order);
                kieSession.insert(result);

                // Fire all rules
                int rulesFired = kieSession.fireAllRules();
                log.info("Validation rules fired: {}", rulesFired);

                // Update order status based on validation
                if (result.hasErrors()) {
                    order.setStatus(Order.OrderStatus.REJECTED);
                    log.warn("Order validation failed: {}", result.getErrors());
                } else {
                    order.setStatus(Order.OrderStatus.VALIDATED);
                    log.info("Order validation passed");
                }

                return result;

            } catch (Exception e) {
                log.error("Error during rule execution", e);
                result.addError("Rule execution failed: " + e.getMessage());
                order.setStatus(Order.OrderStatus.REJECTED);
                return result;
            } finally {
                kieSession.dispose();
            }
        }
    }

    /**
     * Calculate discount using DRL rules
     */
    public BigDecimal calculateDiscount(Order order, Customer customer) {
        try (KieSession kieSession = kieContainer.newKieSession()) {
            // Initialize the map with a default value to avoid null
            Map<String, Object> results = new HashMap<>();
            results.put("discount", BigDecimal.ZERO);

            try {
                log.debug("Calculating discount for order: {}, customer: {}", order.getOrderId(), customer.getTier());

                // Insert facts
                kieSession.insert(order);
                kieSession.insert(customer);

                // Use global to capture result - set it before firing rules
                kieSession.setGlobal("discountResult", results);

                // Fire rules
                int rulesFired = kieSession.fireAllRules();
                log.info("Discount rules fired: {}", rulesFired);

                // Extract discount from results - now it will never be null
                BigDecimal discount = (BigDecimal) results.getOrDefault("discount", BigDecimal.ZERO);
                order.setDiscountAmount(discount);
                order.calculateFinalAmount();

                log.info("Calculated discount: {}, final amount: {}", discount, order.getFinalAmount());
                return discount;

            } catch (Exception e) {
                log.error("Error during discount calculation", e);
                return BigDecimal.ZERO;
            } finally {
                kieSession.dispose();
            }
        }
    }

    /**
     * Process complete order workflow
     */
    public Order processOrder(Order order, Customer customer) {
        log.info("Processing order: {}", order.getOrderId());

        // Validate order first
        ValidationResult validation = validateOrder(order);
        if (validation.hasErrors()) {
            log.warn("Order validation failed, cannot process: {}", validation.getErrors());
            return order;
        }

        // Calculate discount
        BigDecimal discount = calculateDiscount(order, customer);
        log.info("Discount applied: {}", discount);

        // Update order status
        order.setStatus(Order.OrderStatus.PROCESSING);
        log.info("Order processed successfully: {}", order.getOrderId());

        return order;
    }
}