package com.hotel.booking.controller;

import com.hotel.booking.dto.ApiDtos.BookingResponse;
import com.hotel.booking.dto.ApiDtos.HousekeepingResponse;
import com.hotel.booking.dto.ApiDtos.HousekeepingUpdateRequest;
import com.hotel.booking.dto.ApiDtos.WalkInBookingRequest;
import com.hotel.booking.model.BookingStatus;
import com.hotel.booking.service.BookingService;
import com.hotel.booking.service.HousekeepingService;
import com.hotel.booking.service.ReceptionistBookingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reception/bookings")
public class ReceptionController {
    private final BookingService bookingService;
    private final HousekeepingService housekeepingService;
    private final ReceptionistBookingService receptionistBookingService;

    public ReceptionController(BookingService bookingService, HousekeepingService housekeepingService,
                               ReceptionistBookingService receptionistBookingService) {
        this.bookingService = bookingService;
        this.housekeepingService = housekeepingService;
        this.receptionistBookingService = receptionistBookingService;
    }

    @PatchMapping("/{id}/check-in")
    public BookingResponse checkIn(@PathVariable Long id) {
        return bookingService.response(bookingService.changeGuestStatus(id, BookingStatus.CHECKED_IN));
    }

    @PatchMapping("/{id}/check-out")
    public BookingResponse checkOut(@PathVariable Long id) {
        return bookingService.response(bookingService.changeGuestStatus(id, BookingStatus.CHECKED_OUT));
    }

    @org.springframework.web.bind.annotation.PostMapping
    public BookingResponse createWalkIn(@Valid @RequestBody WalkInBookingRequest request) {
        return receptionistBookingService.createWalkIn(request);
    }

    @GetMapping("/housekeeping")
    public java.util.List<HousekeepingResponse> housekeeping() {
        return housekeepingService.list();
    }

    @PutMapping("/housekeeping/{id}")
    public HousekeepingResponse updateHousekeeping(@PathVariable long id,
                                                    @Valid @RequestBody HousekeepingUpdateRequest request) {
        return housekeepingService.update(id, request);
    }
}
