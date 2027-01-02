package com.hotel.booking;

import com.hotel.booking.repository.RoomCategoryRepository;
import com.hotel.booking.repository.RoomRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
class HotelBookingApplicationTest {
    @Autowired private RoomCategoryRepository categories;
    @Autowired private RoomRepository rooms;

    @Test
    void appliesDatabaseMigrationsAndSeedsSixRoomCategories() {
        assertEquals(6, categories.count());
    }

    @Test
    void seedsTwelveBookableRooms() {
        assertEquals(12, rooms.countByActiveTrue());
    }

    @Test
    void convertsSeedRoomPricesToIndianRupees() {
        var standardRoom = rooms.findByRoomNumberIgnoreCase("101").orElseThrow();
        assertEquals(new BigDecimal("9877.00"), standardRoom.getPricePerNight());
    }
}
