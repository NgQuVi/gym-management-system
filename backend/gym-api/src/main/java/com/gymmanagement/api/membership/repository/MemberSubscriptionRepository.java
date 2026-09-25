package com.gymmanagement.api.membership.repository;

import com.gymmanagement.api.membership.domain.MemberSubscription;
import com.gymmanagement.api.membership.domain.SubscriptionStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberSubscriptionRepository extends JpaRepository<MemberSubscription, UUID> {
    List<MemberSubscription> findByMemberIdOrderByStartDateDesc(UUID memberId);
    Optional<MemberSubscription> findFirstByMemberIdAndStatusOrderByEndDateDesc(UUID memberId, SubscriptionStatus status);
    List<MemberSubscription> findByStatusAndEndDateBefore(SubscriptionStatus status, LocalDate date);
}
