package com.gymmanagement.api.membership.service;

import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.membership.dto.HoldRequestResponse;
import com.gymmanagement.api.membership.dto.SubmitHoldRequestRequest;
import com.gymmanagement.api.membership.entity.HoldRequest;
import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.repository.HoldRequestRepository;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberHoldRequestService {

    private final MemberRepository memberRepository;
    private final MemberSubscriptionRepository subscriptionRepository;
    private final HoldRequestRepository holdRequestRepository;

    public MemberHoldRequestService(MemberRepository memberRepository,
                                    MemberSubscriptionRepository subscriptionRepository,
                                    HoldRequestRepository holdRequestRepository) {
        this.memberRepository = memberRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.holdRequestRepository = holdRequestRepository;
    }

    @Transactional
    public HoldRequestResponse submitHoldRequest(UUID accountId, SubmitHoldRequestRequest request) {
        Member member = memberRepository.findByAccountId(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hội viên"));

        MemberSubscription subscription = subscriptionRepository
                .findFirstByMemberIdAndStatusOrderByEndDateDesc(member.getId(), SubscriptionStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Không có gói tập đang hoạt động"));

        HoldRequest holdRequest = new HoldRequest(
                subscription,
                request.startDate(),
                request.endDate(),
                request.reason().trim()
        );

        holdRequestRepository.save(holdRequest);
        return HoldRequestResponse.from(holdRequest);
    }

    @Transactional(readOnly = true)
    public List<HoldRequestResponse> getMyHoldRequests(UUID accountId) {
        Member member = memberRepository.findByAccountId(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hội viên"));

        return holdRequestRepository.findBySubscriptionMemberIdOrderBySubmittedAtDesc(member.getId())
                .stream()
                .map(HoldRequestResponse::from)
                .collect(Collectors.toList());
    }
}
