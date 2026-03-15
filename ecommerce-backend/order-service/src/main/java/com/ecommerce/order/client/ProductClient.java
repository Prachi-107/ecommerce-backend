package com.ecommerce.order.client;

import lombok.Data;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@FeignClient(name = "product-service")
public interface ProductClient {

    @GetMapping("/api/products/{id}")
    ProductResponse getProductById(@PathVariable Long id);

    @PutMapping("/api/products/{id}/stock/deduct")
    void deductStock(@PathVariable Long id, @RequestParam int quantity);

    @Data
    class ProductResponse {
        private Long id;
        private String name;
        private BigDecimal price;
        private Integer stockQuantity;
        private String category;
        private LocalDateTime createdAt;
    }
}
