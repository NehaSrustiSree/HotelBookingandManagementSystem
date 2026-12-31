package com.hotel.booking.repository;

import com.hotel.booking.model.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByBookingId(Long bookingId);

    @Query("select i from Invoice i join fetch i.booking b join fetch b.customer join fetch b.room r join fetch r.category where b.bookingReference = :reference")
    Optional<Invoice> findDetailedByBookingReference(@Param("reference") String reference);
}
