package com.hotel.booking.repository;

import com.hotel.booking.model.Employee;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    boolean existsByEmployeeNumberIgnoreCase(String employeeNumber);

    @EntityGraph(attributePaths = "user")
    List<Employee> findAllByOrderByEmployeeNumber();
}
