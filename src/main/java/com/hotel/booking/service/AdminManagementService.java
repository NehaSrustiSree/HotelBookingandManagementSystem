package com.hotel.booking.service;

import com.hotel.booking.dto.ApiDtos.EmployeeRequest;
import com.hotel.booking.dto.ApiDtos.EmployeeResponse;
import com.hotel.booking.dto.ApiDtos.PaymentResponse;
import com.hotel.booking.dto.ApiDtos.UserResponse;
import com.hotel.booking.model.Employee;
import com.hotel.booking.model.Role;
import com.hotel.booking.model.UserAccount;
import com.hotel.booking.repository.EmployeeRepository;
import com.hotel.booking.repository.PaymentRepository;
import com.hotel.booking.repository.RoleRepository;
import com.hotel.booking.repository.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AdminManagementService {
    private final UserAccountRepository users;
    private final EmployeeRepository employees;
    private final RoleRepository roles;
    private final PaymentRepository payments;
    private final PasswordEncoder passwordEncoder;

    public AdminManagementService(UserAccountRepository users, EmployeeRepository employees,
                                  RoleRepository roles, PaymentRepository payments, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.employees = employees;
        this.roles = roles;
        this.payments = payments;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> customers() {
        return users.findAll().stream()
                .filter(user -> user.getRoles().stream().anyMatch(role -> role.getName().equals("CUSTOMER")))
                .map(user -> new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(),
                        roleNames(user)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> employees() {
        return employees.findAllByOrderByEmployeeNumber().stream().map(this::response).toList();
    }

    @Transactional
    public EmployeeResponse createEmployee(EmployeeRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String employeeNumber = request.employeeNumber().trim();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        if (employees.existsByEmployeeNumberIgnoreCase(employeeNumber)) {
            throw new ApiException(HttpStatus.CONFLICT, "Employee number is already in use");
        }
        Role receptionist = roles.findByName("RECEPTIONIST")
                .orElseThrow(() -> new IllegalStateException("RECEPTIONIST role is missing from database seed data"));
        UserAccount user = users.save(new UserAccount(request.fullName().trim(), email,
                passwordEncoder.encode(request.password()), blankToNull(request.phone()), receptionist));
        return response(employees.save(new Employee(user, employeeNumber, request.jobTitle().trim(), request.hireDate())));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> payments() {
        return payments.findAllByOrderByCreatedAtDesc().stream()
                .map(payment -> new PaymentResponse(payment.getId(), payment.getBooking().getId(), payment.getAmount(),
                        payment.getCurrency(), payment.getStatus(), payment.getMethod(), payment.getTransactionReference(),
                        payment.getRefundedAmount(), payment.getCreatedAt()))
                .toList();
    }

    private EmployeeResponse response(Employee employee) {
        return new EmployeeResponse(employee.getId(), employee.getEmployeeNumber(), employee.getUser().getFullName(),
                employee.getUser().getEmail(), employee.getJobTitle(), employee.getHireDate(), employee.isActive());
    }

    private Set<String> roleNames(UserAccount user) {
        return user.getRoles().stream().map(Role::getName).collect(Collectors.toSet());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
