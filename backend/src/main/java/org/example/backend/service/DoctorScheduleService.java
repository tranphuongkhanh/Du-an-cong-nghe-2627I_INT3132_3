package org.example.backend.service;

import org.example.backend.dto.request.CreateWorkScheduleRequest;
import org.example.backend.dto.request.DayOffRequest;
import org.example.backend.dto.request.UpdateWorkScheduleRequest;
import org.example.backend.dto.response.DayOffResponse;
import org.example.backend.dto.response.WorkScheduleResponse;
import java.time.LocalDate;
import java.util.List;

public interface DoctorScheduleService {
    List<WorkScheduleResponse> list(Long accountId, LocalDate from, LocalDate to);
    WorkScheduleResponse create(Long accountId, CreateWorkScheduleRequest request);
    WorkScheduleResponse update(Long accountId, Long scheduleId, UpdateWorkScheduleRequest request);
    void delete(Long accountId, Long scheduleId);
    DayOffResponse dayOff(Long accountId, DayOffRequest request);
    DayOffResponse adminDayOff(Long doctorId, DayOffRequest request);
    WorkScheduleResponse adminUpdate(Long scheduleId, UpdateWorkScheduleRequest request);
}
