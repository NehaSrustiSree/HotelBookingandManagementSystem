package com.hotel.booking.repository;

import com.hotel.booking.model.HousekeepingTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HousekeepingRepository extends JpaRepository<HousekeepingTask, Long> {
    List<HousekeepingTask> findAllByOrderByUpdatedAtDesc();
}
