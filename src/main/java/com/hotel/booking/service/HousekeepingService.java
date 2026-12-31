package com.hotel.booking.service;

import com.hotel.booking.dto.ApiDtos.HousekeepingResponse;
import com.hotel.booking.dto.ApiDtos.HousekeepingUpdateRequest;
import com.hotel.booking.model.HousekeepingTask;
import com.hotel.booking.repository.HousekeepingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class HousekeepingService {
    private final HousekeepingRepository tasks;

    public HousekeepingService(HousekeepingRepository tasks) {
        this.tasks = tasks;
    }

    @Transactional(readOnly = true)
    public List<HousekeepingResponse> list() {
        return tasks.findAllByOrderByUpdatedAtDesc().stream().map(this::response).toList();
    }

    @Transactional
    public HousekeepingResponse update(long id, HousekeepingUpdateRequest request) {
        HousekeepingTask task = tasks.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Housekeeping task not found"));
        task.update(request.status(), request.notes());
        return response(task);
    }

    private HousekeepingResponse response(HousekeepingTask task) {
        return new HousekeepingResponse(task.getId(), task.getRoom().getRoomNumber(), task.getStatus(),
                task.getNotes(), task.getUpdatedAt());
    }
}
