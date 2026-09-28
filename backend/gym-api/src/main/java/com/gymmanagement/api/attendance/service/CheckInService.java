package com.gymmanagement.api.attendance.service;

import com.gymmanagement.api.attendance.dto.CheckInRecordResponse;
import com.gymmanagement.api.attendance.repository.CheckInRecordRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckInService {
    private final CheckInRecordRepository checkInRecordRepository;

    public CheckInService(CheckInRecordRepository checkInRecordRepository) {
        this.checkInRecordRepository = checkInRecordRepository;
    }

    @Transactional(readOnly = true)
    public List<CheckInRecordResponse> findByMember(UUID memberId) {
        return checkInRecordRepository
                .findByMemberIdOrderByCheckInTimeDesc(memberId)
                .stream()
                .map(CheckInRecordResponse::from)
                .toList();
    }
}
