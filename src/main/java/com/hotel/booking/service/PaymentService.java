package com.hotel.booking.service;

import com.hotel.booking.dto.ApiDtos.PaymentRequest;
import com.hotel.booking.dto.ApiDtos.PaymentResponse;
import com.hotel.booking.model.Booking;
import com.hotel.booking.model.BookingStatus;
import com.hotel.booking.model.Invoice;
import com.hotel.booking.model.Payment;
import com.hotel.booking.model.UserAccount;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.booking.repository.InvoiceRepository;
import com.hotel.booking.repository.PaymentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class PaymentService {
    private final BookingRepository bookings;
    private final PaymentRepository payments;
    private final InvoiceRepository invoices;
    private final UserService userService;
    private final NotificationService notificationService;

    public PaymentService(BookingRepository bookings, PaymentRepository payments, InvoiceRepository invoices,
                          UserService userService, NotificationService notificationService) {
        this.bookings = bookings;
        this.payments = payments;
        this.invoices = invoices;
        this.userService = userService;
        this.notificationService = notificationService;
    }

    @Transactional
    public PaymentResponse pay(String email, PaymentRequest request) {
        UserAccount customer = userService.requireByEmail(email);
        Booking booking = bookings.findByReferenceForUpdate(request.bookingReference())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
        if (!booking.getCustomer().getId().equals(customer.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot pay for this booking");
        }
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT
                || booking.getExpiresAt() == null || booking.getExpiresAt().isBefore(java.time.LocalDateTime.now())) {
            throw new ApiException(HttpStatus.CONFLICT, "Booking payment window has expired or booking is not payable");
        }
        if (payments.findByBookingId(booking.getId()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Booking has already been paid");
        }
        Payment payment = payments.save(new Payment(booking, customer, request.method()));
        booking.confirm();
        invoices.save(new Invoice(booking));
        notificationService.create(customer, "Reservation confirmed",
                "Payment received for booking " + booking.getBookingReference() + ". Your invoice is ready.");
        return response(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse get(String email, long id) {
        UserAccount customer = userService.requireByEmail(email);
        Payment payment = payments.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment not found"));
        if (!payment.getCustomer().getId().equals(customer.getId())
                && customer.getRoles().stream().noneMatch(role -> role.getName().equals("ADMIN"))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot view this payment");
        }
        return response(payment);
    }

    @Transactional
    public PaymentResponse refund(long id, BigDecimal amount) {
        Payment paymentReference = payments.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment not found"));
        bookings.findByIdForUpdate(paymentReference.getBooking().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Booking not found"));
        Payment payment = payments.findByIdForUpdate(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment not found"));
        BigDecimal remaining = payment.getAmount().subtract(payment.getRefundedAmount());
        if (amount.signum() <= 0 || amount.compareTo(remaining) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Refund must be positive and cannot exceed the remaining payment");
        }
        payment.refund(amount);
        notificationService.create(payment.getCustomer(), "Payment refund processed",
                "A refund of " + amount + " " + payment.getCurrency() + " was processed for booking "
                        + payment.getBooking().getBookingReference() + ".");
        if (payment.getStatus() == com.hotel.booking.model.PaymentStatus.REFUNDED
                && (payment.getBooking().getStatus() == BookingStatus.CONFIRMED
                || payment.getBooking().getStatus() == BookingStatus.PENDING_PAYMENT)) {
            payment.getBooking().cancel();
        }
        return response(payment);
    }

    private PaymentResponse response(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getBooking().getId(), payment.getAmount(),
                payment.getCurrency(), payment.getStatus(), payment.getMethod(), payment.getTransactionReference(),
                payment.getRefundedAmount(), payment.getCreatedAt());
    }
}
