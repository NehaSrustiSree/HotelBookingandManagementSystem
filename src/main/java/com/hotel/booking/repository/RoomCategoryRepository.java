package com.hotel.booking.repository;

import com.hotel.booking.model.RoomCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoomCategoryRepository extends JpaRepository<RoomCategory, Long> {
    Optional<RoomCategory> findBySlugIgnoreCase(String slug);
}
