package com.gymmanagement.api.membership.service;

import com.gymmanagement.api.membership.dto.MemberSubscriptionResponse;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberSubscriptionService {
    private final MemberSubscriptionRepository subscriptionRepository;

    public MemberSubscriptionService(MemberSubscriptionRepository subscriptionRepository) {
        this.subscriptionRepository = subscriptionRepository;
    }

    @Transactional(readOnly = true)
    public List<MemberSubscriptionResponse> findAllByMember(UUID memberId) {
        return subscriptionRepository
                .findByMemberIdOrderByStartDateDesc(memberId)
                .stream()
                .map(MemberSubscriptionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<MemberSubscriptionResponse> findActiveByMember(UUID memberId) {
        return subscriptionRepository
                .findFirstByMemberIdAndStatusOrderByEndDateDesc(memberId, SubscriptionStatus.ACTIVE)
                .map(MemberSubscriptionResponse::from);
    }
}
