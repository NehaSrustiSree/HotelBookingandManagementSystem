package com.hotel.booking.service;

import com.hotel.booking.dto.ApiDtos.ReviewRequest;
import com.hotel.booking.dto.ApiDtos.ReviewResponse;
import com.hotel.booking.model.Booking;
import com.hotel.booking.model.BookingStatus;
import com.hotel.booking.model.Review;
import com.hotel.booking.model.UserAccount;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.booking.repository.ReviewRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {
    private final ReviewRepository reviews;
    private final BookingRepository bookings;
    private final UserService userService;

    public ReviewService(ReviewRepository reviews, BookingRepository bookings, UserService userService) {
        this.reviews = reviews;
        this.bookings = bookings;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> list() {
        return reviews.findTop20ByOrderByCreatedAtDesc().stream().map(this::response).toList();
    }

    @Transactional
    public ReviewResponse create(String email, String reference, ReviewRequest request) {
        UserAccount customer = userService.requireByEmail(email);
        Booking booking = bookings.findByReference(reference)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
        if (!booking.getCustomer().getId().equals(customer.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot review this booking");
        }
        if (booking.getStatus() != BookingStatus.CHECKED_OUT) {
            throw new ApiException(HttpStatus.CONFLICT, "A review can be submitted after check-out");
        }
        if (request.rating() < 1 || request.rating() > 5) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Rating must be between 1 and 5");
        }
        if (reviews.existsByBookingId(booking.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "This booking already has a review");
        }
        return response(reviews.save(new Review(booking, customer, request.rating(), request.comment().trim())));
    }

    private ReviewResponse response(Review review) {
        return new ReviewResponse(review.getId(), review.getCustomer().getFullName(),
                review.getBooking().getRoom().getCategory().getName(), review.getRating(), review.getComment(),
                review.getCreatedAt());
    }
}
