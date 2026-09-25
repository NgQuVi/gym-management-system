package com.gymmanagement.api.membership.repository;

import com.gymmanagement.api.membership.domain.HoldRequest;
import com.gymmanagement.api.membership.domain.HoldRequestStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HoldRequestRepository extends JpaRepository<HoldRequest, UUID> {
    List<HoldRequest> findBySubscriptionMemberIdOrderBySubmittedAtDesc(UUID memberId);
    List<HoldRequest> findByStatusOrderBySubmittedAtAsc(HoldRequestStatus status);
}
