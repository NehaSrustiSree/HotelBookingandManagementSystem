package com.hotel.booking.service;

import com.hotel.booking.dto.ApiDtos.CreateBookingRequest;
import com.hotel.booking.model.Booking;
import com.hotel.booking.model.BookingStatus;
import com.hotel.booking.model.Room;
import com.hotel.booking.model.RoomCategory;
import com.hotel.booking.model.RoomStatus;
import com.hotel.booking.model.UserAccount;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.booking.repository.HousekeepingRepository;
import com.hotel.booking.repository.InvoiceRepository;
import com.hotel.booking.repository.PaymentRepository;
import com.hotel.booking.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {
    @Mock private BookingRepository bookings;
    @Mock private RoomRepository rooms;
    @Mock private UserService userService;
    @Mock private HousekeepingRepository housekeeping;
    @Mock private PaymentRepository payments;
    @Mock private NotificationService notificationService;
    @Mock private InvoiceRepository invoices;
    @Mock private Room room;
    @Mock private RoomCategory category;
    @Mock private UserAccount customer;
    private BookingService service;

    @BeforeEach
    void setUp() {
        service = new BookingService(bookings, rooms, userService, housekeeping, payments, notificationService, invoices, 15);
        when(userService.requireByEmail("guest@example.com")).thenReturn(customer);
        when(rooms.findActiveByIdForUpdate(9L)).thenReturn(Optional.of(room));
        when(room.getStatus()).thenReturn(RoomStatus.AVAILABLE);
        when(room.getMaxGuests()).thenReturn(2);
        when(room.getId()).thenReturn(9L);
    }

    @Test
    void rejectsOverlappingBookingsWithoutSaving() {
        LocalDate checkIn = LocalDate.now().plusDays(3);
        LocalDate checkOut = checkIn.plusDays(2);
        when(bookings.hasOverlappingBooking(eq(9L), eq(checkIn), eq(checkOut), any(), any())).thenReturn(true);

        ApiException error = assertThrows(ApiException.class, () -> service.create("guest@example.com",
                new CreateBookingRequest(9L, checkIn, checkOut, 2)));

        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(bookings, never()).save(any());
    }

    @Test
    void pricesEachNightAndCreatesPendingReservation() {
        LocalDate checkIn = LocalDate.now().plusDays(3);
        LocalDate checkOut = checkIn.plusDays(3);
        when(bookings.hasOverlappingBooking(eq(9L), eq(checkIn), eq(checkOut), any(), any())).thenReturn(false);
        when(room.getPricePerNight()).thenReturn(new BigDecimal("125.00"));
        when(room.getRoomNumber()).thenReturn("204");
        when(room.getCategory()).thenReturn(category);
        when(category.getName()).thenReturn("Deluxe Room");
        when(bookings.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create("guest@example.com", new CreateBookingRequest(9L, checkIn, checkOut, 2));

        assertEquals(new BigDecimal("375.00"), result.totalPrice());
        assertEquals(BookingStatus.PENDING_PAYMENT, result.status());
        verify(rooms).findActiveByIdForUpdate(9L);
        verify(bookings).save(any(Booking.class));
    }
}
