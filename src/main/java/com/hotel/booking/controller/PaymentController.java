package com.hotel.booking.controller;

import com.hotel.booking.dto.ApiDtos.PaymentRequest;
import com.hotel.booking.dto.ApiDtos.PaymentResponse;
import com.hotel.booking.dto.ApiDtos.RefundRequest;
import com.hotel.booking.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public PaymentResponse pay(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PaymentRequest request) {
        return paymentService.pay(jwt.getSubject(), request);
    }

    @GetMapping("/{id}")
    public PaymentResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return paymentService.get(jwt.getSubject(), id);
    }

    @PostMapping("/{id}/refund")
    public PaymentResponse refund(@PathVariable long id, @Valid @RequestBody RefundRequest request) {
        return paymentService.refund(id, request.amount());
    }
}
