package com.gymmanagement.api.membership.repository;

import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MemberSubscriptionRepository extends JpaRepository<MemberSubscription, UUID> {
    List<MemberSubscription> findByMemberIdOrderByStartDateDesc(UUID memberId);
    Optional<MemberSubscription> findFirstByMemberIdAndStatusOrderByEndDateDesc(UUID memberId, SubscriptionStatus status);
    List<MemberSubscription> findByMemberIdAndStatusInOrderByEndDateDesc(UUID memberId, List<SubscriptionStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from MemberSubscription s where s.id = :id")
    Optional<MemberSubscription> findLockedById(@Param("id") UUID id);

    List<MemberSubscription> findByStatusAndEndDateBefore(SubscriptionStatus status, LocalDate date);
}
