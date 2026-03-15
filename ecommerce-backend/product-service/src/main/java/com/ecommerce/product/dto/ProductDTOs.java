package com.ecommerce.product.dto;

import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ProductDTOs {

    @Data
    public static class ProductRequest {
        @NotBlank
        private String name;

        private String description;

        @NotNull @DecimalMin("0.01")
        private BigDecimal price;

        @NotNull @Min(0)
        private Integer stockQuantity;

        @NotBlank
        private String category;

        private String imageUrl;
    }

    @Data
    @Builder
    public static class ProductResponse {
        private Long id;
        private String name;
        private String description;
        private BigDecimal price;
        private Integer stockQuantity;
        private String category;
        private String imageUrl;
        private LocalDateTime createdAt;
    }

    @Data
    public static class StockUpdateRequest {
        @NotNull @Min(0)
        private Integer quantity;
    }
}
