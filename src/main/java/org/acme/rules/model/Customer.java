package org.acme.rules.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Customer {
    private String customerId;
    private String name;
    private String email;
    private CustomerTier tier;
    private Integer loyaltyPoints;
    private Boolean isActive;
    private LocalDateTime registrationDate;

    public enum CustomerTier {
        BRONZE, SILVER, GOLD, PLATINUM
    }
}