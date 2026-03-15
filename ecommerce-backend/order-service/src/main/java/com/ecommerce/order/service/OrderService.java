package com.ecommerce.order.service;

import com.ecommerce.order.client.PaymentClient;
import com.ecommerce.order.client.ProductClient;
import com.ecommerce.order.dto.OrderDTOs.*;
import com.ecommerce.order.model.Order;
import com.ecommerce.order.model.Order.OrderStatus;
import com.ecommerce.order.model.OrderItem;
import com.ecommerce.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductClient productClient;
    private final PaymentClient paymentClient;

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request, String userEmail) {
        // 1. Validate products and build order items
        List<OrderItem> items = request.getItems().stream().map(itemReq -> {
            ProductClient.ProductResponse product = productClient.getProductById(itemReq.getProductId());

            if (product.getStockQuantity() < itemReq.getQuantity()) {
                throw new IllegalStateException("Insufficient stock for: " + product.getName());
            }

            BigDecimal subtotal = product.getPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()));

            return OrderItem.builder()
                    .productId(product.getId())
                    .productName(product.getName())
                    .quantity(itemReq.getQuantity())
                    .unitPrice(product.getPrice())
                    .subtotal(subtotal)
                    .build();
        }).collect(Collectors.toList());

        BigDecimal total = items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 2. Persist order as PENDING
        Order order = Order.builder()
                .userEmail(userEmail)
                .items(items)
                .status(OrderStatus.PENDING)
                .totalAmount(total)
                .shippingAddress(request.getShippingAddress())
                .build();

        items.forEach(item -> item.setOrder(order));
        Order saved = orderRepository.save(order);

        // 3. Process payment
        try {
            PaymentClient.PaymentRequest paymentReq = new PaymentClient.PaymentRequest();
            paymentReq.setOrderId(saved.getId());
            paymentReq.setUserEmail(userEmail);
            paymentReq.setAmount(total);

            PaymentClient.PaymentResponse paymentResp = paymentClient.processPayment(paymentReq);

            if ("SUCCESS".equals(paymentResp.getStatus())) {
                saved.setStatus(OrderStatus.CONFIRMED);
                saved.setPaymentId(paymentResp.getPaymentId());

                // 4. Deduct stock only after payment success
                request.getItems().forEach(itemReq ->
                        productClient.deductStock(itemReq.getProductId(), itemReq.getQuantity()));
            } else {
                saved.setStatus(OrderStatus.PAYMENT_FAILED);
            }
        } catch (Exception e) {
            log.error("Payment processing failed for order {}: {}", saved.getId(), e.getMessage());
            saved.setStatus(OrderStatus.PAYMENT_FAILED);
        }

        return toResponse(orderRepository.save(saved));
    }

    public OrderResponse getOrderById(Long id, String userEmail) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + id));

        if (!order.getUserEmail().equals(userEmail)) {
            throw new SecurityException("Access denied for order: " + id);
        }
        return toResponse(order);
    }

    public Page<OrderResponse> getUserOrders(String userEmail, int page, int size) {
        return orderRepository.findByUserEmailOrderByCreatedAtDesc(userEmail, PageRequest.of(page, size))
                .map(this::toResponse);
    }

    public OrderResponse cancelOrder(Long id, String userEmail) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + id));

        if (!order.getUserEmail().equals(userEmail)) {
            throw new SecurityException("Access denied");
        }
        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
            throw new IllegalStateException("Cannot cancel order in status: " + order.getStatus());
        }

        order.setStatus(OrderStatus.CANCELLED);
        return toResponse(orderRepository.save(order));
    }

    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> OrderItemResponse.builder()
                        .productId(item.getProductId())
                        .productName(item.getProductName())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .subtotal(item.getSubtotal())
                        .build())
                .collect(Collectors.toList());

        return OrderResponse.builder()
                .id(order.getId())
                .userEmail(order.getUserEmail())
                .items(itemResponses)
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .shippingAddress(order.getShippingAddress())
                .paymentId(order.getPaymentId())
                .createdAt(order.getCreatedAt())
                .build();
    }
}
