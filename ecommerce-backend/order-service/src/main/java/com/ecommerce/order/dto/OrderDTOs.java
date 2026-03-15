package com.ecommerce.order.dto;

import com.ecommerce.order.model.Order.OrderStatus;
import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class OrderDTOs {

    @Data
    public static class OrderItemRequest {
        @NotNull
        private Long productId;

        @NotNull @Min(1)
        private Integer quantity;
    }

    @Data
    public static class CreateOrderRequest {
        @NotEmpty
        private List<OrderItemRequest> items;

        @NotBlank
        private String shippingAddress;
    }

    @Data
    @Builder
    public static class OrderItemResponse {
        private Long productId;
        private String productName;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal subtotal;
    }

    @Data
    @Builder
    public static class OrderResponse {
        private Long id;
        private String userEmail;
        private List<OrderItemResponse> items;
        private OrderStatus status;
        private BigDecimal totalAmount;
        private String shippingAddress;
        private String paymentId;
        private LocalDateTime createdAt;
    }
}
