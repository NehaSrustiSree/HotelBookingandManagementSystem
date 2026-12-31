package com.hotel.booking.controller;

import com.hotel.booking.dto.ApiDtos.ReviewRequest;
import com.hotel.booking.dto.ApiDtos.ReviewResponse;
import com.hotel.booking.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {
    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public List<ReviewResponse> list() {
        return reviewService.list();
    }

    @PostMapping("/{bookingReference}")
    public ReviewResponse create(@AuthenticationPrincipal Jwt jwt, @PathVariable String bookingReference,
                                 @Valid @RequestBody ReviewRequest request) {
        return reviewService.create(jwt.getSubject(), bookingReference, request);
    }
}
