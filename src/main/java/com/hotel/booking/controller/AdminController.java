package com.hotel.booking.controller;

import com.hotel.booking.dto.ApiDtos.DashboardResponse;
import com.hotel.booking.dto.ApiDtos.EmployeeRequest;
import com.hotel.booking.dto.ApiDtos.EmployeeResponse;
import com.hotel.booking.dto.ApiDtos.PaymentResponse;
import com.hotel.booking.dto.ApiDtos.UserResponse;
import com.hotel.booking.dto.ApiDtos.RoomResponse;
import com.hotel.booking.service.AdminDashboardService;
import com.hotel.booking.service.AdminManagementService;
import com.hotel.booking.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminDashboardService dashboardService;
    private final AdminManagementService managementService;
    private final RoomService roomService;

    public AdminController(AdminDashboardService dashboardService, AdminManagementService managementService,
                           RoomService roomService) {
        this.dashboardService = dashboardService;
        this.managementService = managementService;
        this.roomService = roomService;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard() {
        return dashboardService.dashboard();
    }

    @GetMapping("/revenue")
    public java.util.Map<String, Object> revenue() {
        DashboardResponse dashboard = dashboardService.dashboard();
        return java.util.Map.of("totalRevenue", dashboard.totalRevenue(), "monthlyRevenue", dashboard.monthlyRevenue());
    }

    @GetMapping("/occupancy")
    public java.util.Map<String, Object> occupancy() {
        DashboardResponse dashboard = dashboardService.dashboard();
        return java.util.Map.of("totalRooms", dashboard.totalRooms(), "availableRooms", dashboard.availableRooms(),
                "occupiedRooms", dashboard.occupiedRooms(), "occupancyPercentage", dashboard.occupancyPercentage());
    }

    @GetMapping("/rooms")
    public java.util.List<RoomResponse> rooms() {
        return roomService.allForAdmin();
    }

    @GetMapping("/customers")
    public java.util.List<UserResponse> customers() {
        return managementService.customers();
    }

    @GetMapping("/employees")
    public java.util.List<EmployeeResponse> employees() {
        return managementService.employees();
    }

    @PostMapping("/employees")
    public EmployeeResponse createEmployee(@Valid @RequestBody EmployeeRequest request) {
        return managementService.createEmployee(request);
    }

    @GetMapping("/payments")
    public java.util.List<PaymentResponse> payments() {
        return managementService.payments();
    }
}
