package com.gymmanagement.api.attendance.repository;

import com.gymmanagement.api.attendance.entity.CheckInRecord;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CheckInRecordRepository extends JpaRepository<CheckInRecord, UUID> {
    List<CheckInRecord> findByMemberIdOrderByCheckInTimeDesc(UUID memberId);

    @EntityGraph(attributePaths = {"member", "subscription", "subscription.membershipPackage", "performedBy"})
    List<CheckInRecord> findByCheckInTimeBetweenOrderByCheckInTimeDesc(Instant from, Instant to);

    @EntityGraph(attributePaths = {"member", "subscription", "subscription.membershipPackage", "performedBy"})
    List<CheckInRecord> findTop50ByOrderByCheckInTimeDesc();

    @EntityGraph(attributePaths = {"member", "subscription", "subscription.membershipPackage", "performedBy"})
    List<CheckInRecord> findByCheckOutTimeIsNullOrderByCheckInTimeDesc();

    Optional<CheckInRecord> findFirstByMemberIdAndCheckOutTimeIsNullOrderByCheckInTimeDesc(UUID memberId);

    long countByCheckInTimeBetween(Instant from, Instant to);
    long countByCheckInTimeBetweenAndCheckOutTimeIsNull(Instant from, Instant to);
    long countByCheckInTimeBetweenAndCheckOutTimeIsNotNull(Instant from, Instant to);
    long countByCheckOutTimeIsNull();
}
