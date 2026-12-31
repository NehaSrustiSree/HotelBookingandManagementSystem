package com.hotel.booking.service;

import com.hotel.booking.dto.ApiDtos.BookingResponse;
import com.hotel.booking.dto.ApiDtos.DashboardResponse;
import com.hotel.booking.dto.ApiDtos.MonthlyRevenue;
import com.hotel.booking.model.BookingStatus;
import com.hotel.booking.model.Payment;
import com.hotel.booking.model.RoomStatus;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.booking.repository.PaymentRepository;
import com.hotel.booking.repository.RoomRepository;
import com.hotel.booking.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminDashboardService {
    private final RoomRepository rooms;
    private final BookingRepository bookings;
    private final PaymentRepository payments;
    private final UserAccountRepository users;
    private final BookingService bookingService;

    public AdminDashboardService(RoomRepository rooms, BookingRepository bookings, PaymentRepository payments,
                                 UserAccountRepository users, BookingService bookingService) {
        this.rooms = rooms;
        this.bookings = bookings;
        this.payments = payments;
        this.users = users;
        this.bookingService = bookingService;
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard() {
        long totalRooms = rooms.countByActiveTrue();
        long occupied = rooms.countByActiveTrueAndStatus(RoomStatus.OCCUPIED);
        long reserved = rooms.countByActiveTrueAndStatus(RoomStatus.RESERVED);
        BigDecimal occupancy = totalRooms == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(occupied + reserved)
                .multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(totalRooms), 2, java.math.RoundingMode.HALF_UP);
        LocalDate today = LocalDate.now();
        List<BookingResponse> recent = bookings.findAllByOrderByCreatedAtDesc().stream().limit(8)
                .map(bookingService::response).toList();
        return new DashboardResponse(totalRooms, rooms.countByActiveTrueAndStatus(RoomStatus.AVAILABLE), occupied,
                users.countCustomers(), bookings.count(), bookings.countByStatus(BookingStatus.PENDING_PAYMENT),
                bookings.countArrivals(today, List.of(BookingStatus.CONFIRMED)),
                bookings.countDepartures(today, List.of(BookingStatus.CHECKED_IN)),
                payments.totalNetRevenue(), occupancy, monthlyRevenue(), recent);
    }

    private List<MonthlyRevenue> monthlyRevenue() {
        YearMonth current = YearMonth.now();
        YearMonth first = current.minusMonths(11);
        LocalDateTime start = first.atDay(1).atStartOfDay();
        Map<YearMonth, BigDecimal> totals = new LinkedHashMap<>();
        for (int i = 0; i < 12; i++) {
            totals.put(first.plusMonths(i), BigDecimal.ZERO);
        }
        for (Payment payment : payments.findByCreatedAtAfter(start)) {
            YearMonth month = YearMonth.from(payment.getCreatedAt());
            if (totals.containsKey(month)) {
                totals.put(month, totals.get(month).add(payment.getAmount().subtract(payment.getRefundedAmount())));
            }
        }
        List<MonthlyRevenue> result = new ArrayList<>();
        totals.forEach((month, amount) -> result.add(new MonthlyRevenue(month.toString(), amount)));
        return result;
    }
}
