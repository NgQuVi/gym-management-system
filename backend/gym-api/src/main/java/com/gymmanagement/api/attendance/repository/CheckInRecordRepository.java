package com.gymmanagement.api.attendance.repository;

import com.gymmanagement.api.attendance.entity.CheckInRecord;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CheckInRecordRepository extends JpaRepository<CheckInRecord, UUID> {
    List<CheckInRecord> findByMemberIdOrderByCheckInTimeDesc(UUID memberId);
    List<CheckInRecord> findByCheckInTimeBetweenOrderByCheckInTimeDesc(Instant from, Instant to);
    Optional<CheckInRecord> findFirstByMemberIdAndCheckOutTimeIsNullOrderByCheckInTimeDesc(UUID memberId);
}
