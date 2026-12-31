package com.hotel.booking.repository;

import com.hotel.booking.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findTop20ByOrderByCreatedAtDesc();
    boolean existsByBookingId(Long bookingId);
    long count();
}
