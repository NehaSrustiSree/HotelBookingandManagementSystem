package com.hotel.booking.repository;

import com.hotel.booking.model.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {

    @Query("""
            select r from Room r
            join fetch r.category
            where r.active = true
              and r.status not in (com.hotel.booking.model.RoomStatus.CLEANING,
                                   com.hotel.booking.model.RoomStatus.MAINTENANCE)
              and (:guests is null or r.maxGuests >= :guests)
              and (:category is null or lower(r.category.slug) = lower(:category))
              and (:checkIn is null or not exists (
                  select b.id from Booking b
                  where b.room = r
                    and b.status in (com.hotel.booking.model.BookingStatus.PENDING_PAYMENT,
                                     com.hotel.booking.model.BookingStatus.CONFIRMED,
                                     com.hotel.booking.model.BookingStatus.CHECKED_IN)
                    and (b.status <> com.hotel.booking.model.BookingStatus.PENDING_PAYMENT
                         or b.expiresAt is null or b.expiresAt > :now)
                    and b.checkIn < :checkOut and b.checkOut > :checkIn
              ))
            order by r.roomNumber
            """)
    List<Room> search(@Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut,
                      @Param("guests") Integer guests, @Param("category") String category,
                      @Param("now") java.time.LocalDateTime now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.id = :id and r.active = true")
    Optional<Room> findActiveByIdForUpdate(@Param("id") Long id);

    Optional<Room> findByRoomNumberIgnoreCase(String roomNumber);

    @Query("select r from Room r join fetch r.category where r.id = :id")
    Optional<Room> findManagedById(@Param("id") Long id);

    long countByStatus(com.hotel.booking.model.RoomStatus status);
    long countByActiveTrue();
    long countByActiveTrueAndStatus(com.hotel.booking.model.RoomStatus status);
    List<Room> findByActiveTrueOrderByRoomNumber();
}
