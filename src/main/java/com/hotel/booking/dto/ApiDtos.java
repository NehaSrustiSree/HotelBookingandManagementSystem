package com.hotel.booking.dto;

import com.hotel.booking.model.BookingStatus;
import com.hotel.booking.model.PaymentMethod;
import com.hotel.booking.model.PaymentStatus;
import com.hotel.booking.model.RoomStatus;
import com.hotel.booking.model.HousekeepingStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.time.LocalDate;

public final class ApiDtos {
    private ApiDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Size(min = 10, max = 72) String password,
            @NotBlank @Pattern(regexp = "[+()0-9 .-]{7,32}") String phone) {
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password, boolean rememberMe) {
    }

    public record ForgotPasswordRequest(@NotBlank @Email String email) {
    }

    public record ResetPasswordRequest(@NotBlank String token, @NotBlank @Size(min = 10, max = 72) String password) {
    }

    public record UserResponse(Long id, String fullName, String email, String phone, Set<String> roles) {
    }

    public record AuthResponse(String accessToken, String tokenType, Instant expiresAt, UserResponse user) {
    }

    public record RoomResponse(Long id, String roomNumber, String category, String categorySlug, String description,
                               BigDecimal pricePerNight, int maxGuests, RoomStatus status, Set<String> amenities,
                               List<ImageResponse> images) {
    }

    public record RoomUpsertRequest(@NotBlank @Size(max = 16) String roomNumber,
                                    @NotBlank String categorySlug,
                                    @NotBlank @Size(max = 1500) String description,
                                    @NotNull @DecimalMin("0.01") BigDecimal pricePerNight,
                                    @Positive int maxGuests, @NotNull RoomStatus status,
                                    Set<@NotBlank @Size(max = 80) String> amenities,
                                    List<@NotBlank String> imageUrls) {
    }

    public record ImageResponse(String imageUrl, String caption) {
    }

    public record CreateBookingRequest(@NotNull Long roomId, @NotNull @Future LocalDate checkIn,
                                       @NotNull @Future LocalDate checkOut, @Positive int guestCount) {
    }

    public record BookingResponse(Long id, String reference, Long roomId, String roomNumber, String category,
                                  LocalDate checkIn, LocalDate checkOut, int guestCount, BookingStatus status,
                                  BigDecimal totalPrice, String currency, LocalDateTime createdAt) {
    }

    public record PaymentRequest(@NotBlank String bookingReference, @NotNull PaymentMethod method) {
    }

    public record PaymentResponse(Long id, Long bookingId, BigDecimal amount, String currency,
                                  PaymentStatus status, PaymentMethod method, String transactionReference,
                                  BigDecimal refundedAmount, LocalDateTime createdAt) {
    }

    public record RefundRequest(@NotNull @Positive BigDecimal amount) {
    }

    public record ProfileUpdateRequest(@NotBlank @Size(max = 120) String fullName, @Size(max = 32) String phone) {
    }

    public record ReviewRequest(@Positive int rating, @NotBlank @Size(max = 1200) String comment) {
    }

    public record ReviewResponse(Long id, String customerName, String category, int rating, String comment,
                                 LocalDateTime createdAt) {
    }

    public record MonthlyRevenue(String month, BigDecimal revenue) {
    }

    public record DashboardResponse(long totalRooms, long availableRooms, long occupiedRooms, long totalCustomers,
                                    long totalReservations, long pendingReservations, long todayCheckIns,
                                    long todayCheckOuts, BigDecimal totalRevenue, BigDecimal occupancyPercentage,
                                    List<MonthlyRevenue> monthlyRevenue, List<BookingResponse> recentBookings) {
    }

    public record HousekeepingResponse(Long id, String roomNumber, HousekeepingStatus status, String notes,
                                       LocalDateTime updatedAt) {
    }

    public record HousekeepingUpdateRequest(@NotNull HousekeepingStatus status, @Size(max = 1000) String notes) {
    }

    public record EmployeeRequest(@NotBlank @Size(max = 120) String fullName,
                                  @NotBlank @Email @Size(max = 190) String email,
                                  @NotBlank @Size(min = 12, max = 72) String password,
                                  @Size(max = 32) String phone,
                                  @NotBlank @Size(max = 32) String employeeNumber,
                                  @NotBlank @Size(max = 80) String jobTitle,
                                  @NotNull LocalDate hireDate) {
    }

    public record EmployeeResponse(Long id, String employeeNumber, String fullName, String email,
                                   String jobTitle, LocalDate hireDate, boolean active) {
    }

    public record WalkInBookingRequest(@NotBlank @Size(max = 120) String guestName,
                                       @NotBlank @Email @Size(max = 190) String guestEmail,
                                       @Size(max = 32) String phone,
                                       @NotNull Long roomId,
                                       @NotNull @Future LocalDate checkIn,
                                       @NotNull @Future LocalDate checkOut,
                                       @Positive int guestCount) {
    }

    public record NotificationResponse(Long id, String title, String message, boolean read, LocalDateTime createdAt) {
    }
}
