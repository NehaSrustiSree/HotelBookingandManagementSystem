package com.hotel.booking.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount customer;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PaymentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PaymentMethod method;

    @Column(name = "transaction_reference", nullable = false, unique = true, length = 48)
    private String transactionReference;

    @Column(name = "refunded_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "refunded_at")
    private LocalDateTime refundedAt;

    protected Payment() {
    }

    public Payment(Booking booking, UserAccount customer, PaymentMethod method) {
        this.booking = booking;
        this.customer = customer;
        this.amount = booking.getTotalPrice();
        this.currency = booking.getCurrency();
        this.method = method;
        this.status = PaymentStatus.SUCCEEDED;
        this.transactionReference = "SIM-" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 20).toUpperCase();
        this.refundedAmount = BigDecimal.ZERO;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Booking getBooking() { return booking; }
    public UserAccount getCustomer() { return customer; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public PaymentStatus getStatus() { return status; }
    public PaymentMethod getMethod() { return method; }
    public String getTransactionReference() { return transactionReference; }
    public BigDecimal getRefundedAmount() { return refundedAmount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getRefundedAt() { return refundedAt; }

    public void refund(BigDecimal amount) {
        refundedAmount = refundedAmount.add(amount);
        status = refundedAmount.compareTo(this.amount) == 0 ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED;
        refundedAt = LocalDateTime.now();
    }
}
