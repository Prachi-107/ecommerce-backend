package com.ecommerce.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PaymentDTOs {

    @Data
    public static class PaymentRequest {
        @NotNull
        private Long orderId;

        @NotBlank
        private String userEmail;

        @NotNull @DecimalMin("0.01")
        private BigDecimal amount;
    }

    @Data
    @Builder
    public static class PaymentResponse {
        private String paymentId;
        private Long orderId;
        private String userEmail;
        private BigDecimal amount;
        private String status;
        private String message;
        private LocalDateTime createdAt;
    }
}
