package com.hotel.booking.service;

import com.hotel.booking.dto.ApiDtos.BookingResponse;
import com.hotel.booking.dto.ApiDtos.CreateBookingRequest;
import com.hotel.booking.dto.ApiDtos.WalkInBookingRequest;
import com.hotel.booking.model.Role;
import com.hotel.booking.model.UserAccount;
import com.hotel.booking.repository.RoleRepository;
import com.hotel.booking.repository.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

@Service
public class ReceptionistBookingService {
    private final UserAccountRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final BookingService bookings;
    private final SecureRandom secureRandom = new SecureRandom();

    public ReceptionistBookingService(UserAccountRepository users, RoleRepository roles,
                                      PasswordEncoder passwordEncoder, BookingService bookings) {
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.bookings = bookings;
    }

    @Transactional
    public BookingResponse createWalkIn(WalkInBookingRequest request) {
        String email = request.guestEmail().trim().toLowerCase(Locale.ROOT);
        UserAccount customer = users.findByEmailIgnoreCase(email).orElseGet(() -> createGuest(request, email));
        if (customer.getRoles().stream().noneMatch(role -> role.getName().equals("CUSTOMER"))) {
            throw new ApiException(HttpStatus.CONFLICT, "That email belongs to a staff account");
        }
        return bookings.createOffline(email, new CreateBookingRequest(request.roomId(), request.checkIn(),
                request.checkOut(), request.guestCount()));
    }

    private UserAccount createGuest(WalkInBookingRequest request, String email) {
        Role customerRole = roles.findByName("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException("CUSTOMER role is missing from database seed data"));
        byte[] random = new byte[32];
        secureRandom.nextBytes(random);
        String temporaryPassword = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        return users.save(new UserAccount(request.guestName().trim(), email, passwordEncoder.encode(temporaryPassword),
                request.phone() == null || request.phone().isBlank() ? null : request.phone().trim(), customerRole));
    }
}
