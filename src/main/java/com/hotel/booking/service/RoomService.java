package com.hotel.booking.service;

import com.hotel.booking.dto.ApiDtos.ImageResponse;
import com.hotel.booking.dto.ApiDtos.RoomResponse;
import com.hotel.booking.dto.ApiDtos.RoomUpsertRequest;
import com.hotel.booking.model.Room;
import com.hotel.booking.model.RoomCategory;
import com.hotel.booking.model.RoomImage;
import com.hotel.booking.repository.RoomCategoryRepository;
import com.hotel.booking.repository.RoomRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class RoomService {
    private final RoomRepository rooms;
    private final RoomCategoryRepository categories;

    public RoomService(RoomRepository rooms, RoomCategoryRepository categories) {
        this.rooms = rooms;
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> search(LocalDate checkIn, LocalDate checkOut, Integer guests, String category) {
        if ((checkIn == null) != (checkOut == null)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Both check-in and check-out dates are required");
        }
        if (checkIn != null && (!checkOut.isAfter(checkIn) || checkIn.isBefore(LocalDate.now()))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Dates must be in the future and check-out must follow check-in");
        }
        if (guests != null && guests < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Guest count must be positive");
        }
        return rooms.search(checkIn, checkOut, guests, blankToNull(category), LocalDateTime.now())
                .stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse get(long id) {
        return rooms.findById(id).filter(Room::isActive).map(this::response)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Room not found"));
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> allForAdmin() {
        return rooms.findByActiveTrueOrderByRoomNumber().stream().map(this::response).toList();
    }

    @Transactional
    public RoomResponse create(RoomUpsertRequest request) {
        if (rooms.findByRoomNumberIgnoreCase(request.roomNumber().trim()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Room number is already in use");
        }
        RoomCategory category = findCategory(request.categorySlug());
        Room room = new Room(request.roomNumber().trim(), category, request.description().trim(),
                request.pricePerNight(), request.maxGuests(), request.status(),
                request.amenities() == null ? java.util.Set.of() : request.amenities());
        addImages(room, request.imageUrls());
        return response(rooms.save(room));
    }

    @Transactional
    public RoomResponse update(long id, RoomUpsertRequest request) {
        Room room = rooms.findManagedById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Room not found"));
        rooms.findByRoomNumberIgnoreCase(request.roomNumber().trim()).filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> { throw new ApiException(HttpStatus.CONFLICT, "Room number is already in use"); });
        room.update(request.roomNumber().trim(), findCategory(request.categorySlug()), request.description().trim(),
                request.pricePerNight(), request.maxGuests(), request.status(), true,
                request.amenities() == null ? java.util.Set.of() : request.amenities());
        room.getImages().clear();
        addImages(room, request.imageUrls());
        return response(room);
    }

    @Transactional
    public void delete(long id) {
        Room room = rooms.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Room not found"));
        room.update(room.getRoomNumber(), room.getCategory(), room.getDescription(), room.getPricePerNight(),
                room.getMaxGuests(), room.getStatus(), false, room.getAmenities());
    }

    private RoomResponse response(Room room) {
        return new RoomResponse(room.getId(), room.getRoomNumber(), room.getCategory().getName(),
                room.getCategory().getSlug(), room.getDescription(), room.getPricePerNight(), room.getMaxGuests(),
                room.getStatus(), room.getAmenities(), room.getImages().stream()
                .map(image -> new ImageResponse(image.getImageUrl(), image.getCaption())).toList());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private RoomCategory findCategory(String slug) {
        return categories.findBySlugIgnoreCase(slug.trim())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Room category was not found"));
    }

    private void addImages(Room room, List<String> imageUrls) {
        if (imageUrls == null) {
            return;
        }
        if (imageUrls.size() > 10) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A room may have at most 10 images");
        }
        int order = 0;
        for (String url : imageUrls) {
            room.addImage(new RoomImage(room, url.trim(), room.getCategory().getName(), order++));
        }
    }
}
