package com.hotel.booking.repository;

import com.hotel.booking.model.Booking;
import com.hotel.booking.model.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    @Query("""
            select b from Booking b
            join fetch b.room r join fetch r.category
            join fetch b.customer
            where b.bookingReference = :reference
            """)
    Optional<Booking> findByReference(@Param("reference") String reference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select b from Booking b
            join fetch b.room r join fetch r.category
            join fetch b.customer
            where b.bookingReference = :reference
            """)
    Optional<Booking> findByReferenceForUpdate(@Param("reference") String reference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b join fetch b.room join fetch b.customer where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select case when count(b) > 0 then true else false end from Booking b
            where b.room.id = :roomId
              and b.status in :statuses
              and (b.status <> com.hotel.booking.model.BookingStatus.PENDING_PAYMENT
                   or b.expiresAt is null or b.expiresAt > :now)
              and b.checkIn < :checkOut and b.checkOut > :checkIn
            """)
    boolean hasOverlappingBooking(@Param("roomId") Long roomId, @Param("checkIn") LocalDate checkIn,
                                  @Param("checkOut") LocalDate checkOut,
                                  @Param("statuses") List<BookingStatus> statuses,
                                  @Param("now") LocalDateTime now);

    List<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<Booking> findAllByOrderByCreatedAtDesc();
    long countByStatus(BookingStatus status);
    @Query("select count(b) from Booking b where b.checkIn = :date and b.status in :statuses")
    long countArrivals(@Param("date") LocalDate date, @Param("statuses") List<BookingStatus> statuses);

    @Query("select count(b) from Booking b where b.checkOut = :date and b.status in :statuses")
    long countDepartures(@Param("date") LocalDate date, @Param("statuses") List<BookingStatus> statuses);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Booking> findByStatusAndExpiresAtBefore(BookingStatus status, LocalDateTime expiresAt);
}
