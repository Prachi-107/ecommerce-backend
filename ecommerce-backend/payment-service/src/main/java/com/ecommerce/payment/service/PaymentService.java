package com.ecommerce.payment.service;

import com.ecommerce.payment.dto.PaymentDTOs.*;
import com.ecommerce.payment.model.Payment;
import com.ecommerce.payment.model.Payment.PaymentStatus;
import com.ecommerce.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;

    @Value("${payment.mock.success-rate}")
    private double successRate;

    private final Random random = new Random();

    public PaymentResponse processPayment(PaymentRequest request) {
        log.info("Processing payment for order {} — amount: {}", request.getOrderId(), request.getAmount());

        // Simulate processing delay (real gateway latency)
        simulateGatewayLatency();

        boolean isSuccess = random.nextDouble() < successRate;

        Payment payment = Payment.builder()
                .orderId(request.getOrderId())
                .userEmail(request.getUserEmail())
                .amount(request.getAmount())
                .status(isSuccess ? PaymentStatus.SUCCESS : PaymentStatus.FAILED)
                .failureReason(isSuccess ? null : "Insufficient funds / Gateway timeout")
                .build();

        Payment saved = paymentRepository.save(payment);
        log.info("Payment {} — status: {}", saved.getPaymentId(), saved.getStatus());

        return PaymentResponse.builder()
                .paymentId(saved.getPaymentId())
                .orderId(saved.getOrderId())
                .userEmail(saved.getUserEmail())
                .amount(saved.getAmount())
                .status(saved.getStatus().name())
                .message(isSuccess ? "Payment processed successfully" : saved.getFailureReason())
                .createdAt(saved.getCreatedAt())
                .build();
    }

    public PaymentResponse getPaymentByOrderId(Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("No payment found for order: " + orderId));
        return toResponse(payment);
    }

    public PaymentResponse getPaymentById(String paymentId) {
        Payment payment = paymentRepository.findByPaymentId(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));
        return toResponse(payment);
    }

    public List<PaymentResponse> getUserPayments(String userEmail) {
        return paymentRepository.findByUserEmailOrderByCreatedAtDesc(userEmail)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public PaymentResponse refundPayment(String paymentId) {
        Payment payment = paymentRepository.findByPaymentId(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new IllegalStateException("Only successful payments can be refunded");
        }

        payment.setStatus(PaymentStatus.REFUNDED);
        return toResponse(paymentRepository.save(payment));
    }

    private void simulateGatewayLatency() {
        try {
            Thread.sleep(100 + random.nextInt(200)); // 100–300ms mock latency
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private PaymentResponse toResponse(Payment p) {
        return PaymentResponse.builder()
                .paymentId(p.getPaymentId())
                .orderId(p.getOrderId())
                .userEmail(p.getUserEmail())
                .amount(p.getAmount())
                .status(p.getStatus().name())
                .message(p.getStatus() == PaymentStatus.FAILED ? p.getFailureReason() : "OK")
                .createdAt(p.getCreatedAt())
                .build();
    }
}
