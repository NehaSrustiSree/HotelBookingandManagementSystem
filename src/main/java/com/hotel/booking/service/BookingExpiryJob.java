package com.hotel.booking.service;

import com.hotel.booking.model.BookingStatus;
import com.hotel.booking.repository.BookingRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
public class BookingExpiryJob {
    private final BookingRepository bookings;

    public BookingExpiryJob(BookingRepository bookings) {
        this.bookings = bookings;
    }

    @Scheduled(fixedDelayString = "${app.booking.expiry-scan-ms:60000}")
    @Transactional
    public void expirePendingBookings() {
        bookings.findByStatusAndExpiresAtBefore(BookingStatus.PENDING_PAYMENT, LocalDateTime.now())
                .forEach(booking -> booking.cancel());
    }
}
