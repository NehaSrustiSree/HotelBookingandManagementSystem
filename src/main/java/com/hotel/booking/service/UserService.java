package com.hotel.booking.service;

import com.hotel.booking.dto.ApiDtos.ProfileUpdateRequest;
import com.hotel.booking.dto.ApiDtos.UserResponse;
import com.hotel.booking.model.UserAccount;
import com.hotel.booking.repository.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;

@Service
public class UserService {
    private final UserAccountRepository users;

    public UserService(UserAccountRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public UserAccount requireByEmail(String email) {
        return users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @Transactional(readOnly = true)
    public UserResponse profile(String email) {
        return response(requireByEmail(email));
    }

    @Transactional
    public UserResponse update(String email, ProfileUpdateRequest request) {
        UserAccount user = requireByEmail(email);
        user.updateProfile(request.fullName().trim(), request.phone() == null ? null : request.phone().trim());
        return response(user);
    }

    public UserResponse response(UserAccount user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(),
                user.getRoles().stream().map(role -> role.getName().toUpperCase(Locale.ROOT)).collect(java.util.stream.Collectors.toSet()));
    }
}
