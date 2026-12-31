package com.hotel.booking.controller;

import com.hotel.booking.dto.ApiDtos.BookingResponse;
import com.hotel.booking.dto.ApiDtos.CreateBookingRequest;
import com.hotel.booking.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public BookingResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateBookingRequest request) {
        return bookingService.create(jwt.getSubject(), request);
    }

    @GetMapping("/my-bookings")
    public List<BookingResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return bookingService.mine(jwt.getSubject());
    }

    @GetMapping("/{reference}")
    public BookingResponse getOne(@AuthenticationPrincipal Jwt jwt, @PathVariable String reference) {
        return bookingService.getOne(jwt.getSubject(), reference);
    }

    @GetMapping
    public List<BookingResponse> all() {
        return bookingService.all();
    }

    @PatchMapping("/{reference}/cancel")
    public BookingResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable String reference) {
        return bookingService.response(bookingService.cancel(jwt.getSubject(), reference));
    }

}
