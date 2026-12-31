package com.hotel.booking.service;

import com.hotel.booking.dto.ApiDtos.BookingResponse;
import com.hotel.booking.dto.ApiDtos.CreateBookingRequest;
import com.hotel.booking.model.Booking;
import com.hotel.booking.model.BookingStatus;
import com.hotel.booking.model.HousekeepingTask;
import com.hotel.booking.model.Invoice;
import com.hotel.booking.model.Room;
import com.hotel.booking.model.RoomStatus;
import com.hotel.booking.model.UserAccount;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.booking.repository.HousekeepingRepository;
import com.hotel.booking.repository.InvoiceRepository;
import com.hotel.booking.repository.PaymentRepository;
import com.hotel.booking.repository.RoomRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class BookingService {
    private static final List<BookingStatus> ACTIVE_STATUSES = List.of(
            BookingStatus.PENDING_PAYMENT, BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN);

    private final BookingRepository bookings;
    private final RoomRepository rooms;
    private final UserService userService;
    private final HousekeepingRepository housekeeping;
    private final PaymentRepository payments;
    private final NotificationService notificationService;
    private final InvoiceRepository invoices;
    private final long pendingMinutes;

    public BookingService(BookingRepository bookings, RoomRepository rooms, UserService userService,
                          HousekeepingRepository housekeeping,
                          PaymentRepository payments,
                          NotificationService notificationService,
                          InvoiceRepository invoices,
                          @Value("${app.booking.pending-minutes:15}") long pendingMinutes) {
        this.bookings = bookings;
        this.rooms = rooms;
        this.userService = userService;
        this.housekeeping = housekeeping;
        this.payments = payments;
        this.notificationService = notificationService;
        this.invoices = invoices;
        this.pendingMinutes = pendingMinutes;
    }

    @Transactional
    public BookingResponse create(String email, CreateBookingRequest request) {
        return createReservation(email, request, false);
    }

    @Transactional
    public BookingResponse createOffline(String customerEmail, CreateBookingRequest request) {
        return createReservation(customerEmail, request, true);
    }

    private BookingResponse createReservation(String email, CreateBookingRequest request, boolean offline) {
        validateDates(request.checkIn(), request.checkOut());
        UserAccount customer = userService.requireByEmail(email);
        Room room = rooms.findActiveByIdForUpdate(request.roomId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Room not found"));
        if (room.getStatus() == RoomStatus.CLEANING || room.getStatus() == RoomStatus.MAINTENANCE) {
            throw new ApiException(HttpStatus.CONFLICT, "Room is not currently bookable");
        }
        if (request.guestCount() > room.getMaxGuests()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Guest count exceeds this room's capacity");
        }
        LocalDateTime now = LocalDateTime.now();
        if (bookings.hasOverlappingBooking(room.getId(), request.checkIn(), request.checkOut(), ACTIVE_STATUSES, now)) {
            throw new ApiException(HttpStatus.CONFLICT, "Room is already booked for some or all of these dates");
        }
        long nights = java.time.temporal.ChronoUnit.DAYS.between(request.checkIn(), request.checkOut());
        BigDecimal total = room.getPricePerNight().multiply(BigDecimal.valueOf(nights));
        String reference = UUID.randomUUID().toString().replace("-", "").substring(0, 20).toUpperCase();
        Booking booking = new Booking(reference, customer, room, request.checkIn(), request.checkOut(),
                request.guestCount(), total, offline ? null : now.plusMinutes(pendingMinutes));
        if (offline) {
            booking.confirm();
        }
        booking = bookings.save(booking);
        notificationService.create(customer, offline ? "Reservation confirmed at the desk" : "Reservation started",
                offline ? "Your front-desk reservation " + reference + " is confirmed."
                        : "Your booking " + reference + " is reserved for " + pendingMinutes + " minutes while payment is completed.");
        return response(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> mine(String email) {
        UserAccount customer = userService.requireByEmail(email);
        return bookings.findByCustomerIdOrderByCreatedAtDesc(customer.getId()).stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> all() {
        return bookings.findAllByOrderByCreatedAtDesc().stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getOne(String email, String reference) {
        UserAccount viewer = userService.requireByEmail(email);
        Booking booking = bookings.findByReference(reference)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
        boolean staff = viewer.getRoles().stream().anyMatch(role ->
                role.getName().equals("ADMIN") || role.getName().equals("RECEPTIONIST"));
        if (!staff && !booking.getCustomer().getId().equals(viewer.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot view this booking");
        }
        return response(booking);
    }

    @Transactional
    public Booking cancel(String email, String reference) {
        UserAccount customer = userService.requireByEmail(email);
        Booking booking = bookings.findByReferenceForUpdate(reference)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
        if (!booking.getCustomer().getId().equals(customer.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot cancel this booking");
        }
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ApiException(HttpStatus.CONFLICT, "This booking can no longer be cancelled");
        }
        payments.findByBookingIdForUpdate(booking.getId()).ifPresent(payment -> {
            BigDecimal remaining = payment.getAmount().subtract(payment.getRefundedAmount());
            if (remaining.signum() > 0) {
                payment.refund(remaining);
            }
        });
        booking.cancel();
        notificationService.create(customer, "Reservation cancelled",
                "Booking " + booking.getBookingReference() + " has been cancelled. Any successful simulated payment was refunded.");
        return booking;
    }

    @Transactional
    public Booking changeGuestStatus(Long id, BookingStatus targetStatus) {
        Booking booking = bookings.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
        if (targetStatus == BookingStatus.CHECKED_IN && booking.getStatus() == BookingStatus.CONFIRMED) {
            if (booking.getCheckIn().isAfter(LocalDate.now())) {
                throw new ApiException(HttpStatus.CONFLICT, "Check-in date has not started");
            }
            booking.checkIn();
            notificationService.create(booking.getCustomer(), "Welcome to Aurelia",
                    "Your stay in room " + booking.getRoom().getRoomNumber() + " has started.");
        } else if (targetStatus == BookingStatus.CHECKED_OUT && booking.getStatus() == BookingStatus.CHECKED_IN) {
            booking.checkOut();
            housekeeping.save(new HousekeepingTask(booking.getRoom(), "Post-stay room cleaning"));
            if (invoices.findByBookingId(booking.getId()).isEmpty()) {
                invoices.save(new Invoice(booking));
            }
            notificationService.create(booking.getCustomer(), "Thank you for staying",
                    "Check-out is complete. We hope to welcome you back soon.");
        } else {
            throw new ApiException(HttpStatus.CONFLICT, "Booking cannot transition to " + targetStatus);
        }
        return booking;
    }

    public BookingResponse response(Booking booking) {
        return new BookingResponse(booking.getId(), booking.getBookingReference(), booking.getRoom().getId(),
                booking.getRoom().getRoomNumber(), booking.getRoom().getCategory().getName(), booking.getCheckIn(),
                booking.getCheckOut(), booking.getGuestCount(), booking.getStatus(), booking.getTotalPrice(),
                booking.getCurrency(), booking.getCreatedAt());
    }

    private void validateDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null || !checkIn.isAfter(LocalDate.now()) || !checkOut.isAfter(checkIn)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Check-in must be in the future and check-out must follow it");
        }
    }
}
