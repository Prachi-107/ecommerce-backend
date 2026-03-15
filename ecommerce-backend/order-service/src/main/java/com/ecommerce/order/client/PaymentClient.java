package com.ecommerce.order.client;

import lombok.Data;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;

@FeignClient(name = "payment-service")
public interface PaymentClient {

    @PostMapping("/api/payments/process")
    PaymentResponse processPayment(@RequestBody PaymentRequest request);

    @Data
    class PaymentRequest {
        private Long orderId;
        private String userEmail;
        private BigDecimal amount;
    }

    @Data
    class PaymentResponse {
        private String paymentId;
        private String status;
        private String message;
    }
}
