package com.gymmanagement.api.membership.service;

import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.membership.dto.HoldRequestResponse;
import com.gymmanagement.api.membership.dto.SubmitHoldRequestRequest;
import com.gymmanagement.api.membership.entity.HoldRequest;
import com.gymmanagement.api.membership.entity.HoldRequestStatus;
import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.repository.HoldRequestRepository;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.time.LocalDate;
import java.time.Instant;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberHoldRequestService {
    public static final int MIN_PACKAGE_DURATION_DAYS = 90;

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
                .findFirstByMemberIdAndStatusOrderByEndDateDesc(
                        member.getId(), SubscriptionStatus.ON_HOLD)
                .or(() -> subscriptionRepository
                        .findFirstByMemberIdAndStatusOrderByEndDateDesc(
                                member.getId(), SubscriptionStatus.ACTIVE))
                .orElseThrow(() -> new ResourceNotFoundException("Không có gói tập đang hoạt động"));

        if (subscription.getStatus() == SubscriptionStatus.ON_HOLD) {
            throw new IllegalStateException(
                    "Gói tập đang được bảo lưu, bạn không thể gửi thêm yêu cầu mới");
        }
        if (subscription.getMembershipPackage().getDurationDays() < MIN_PACKAGE_DURATION_DAYS) {
            throw new IllegalStateException(
                    "Không thể bảo lưu đối với gói tập dưới 3 tháng");
        }

        LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
        if (request.startDate().isBefore(today)) {
            throw new IllegalArgumentException("Ngày bắt đầu bảo lưu không được nằm trong quá khứ");
        }
        if (request.startDate().isAfter(subscription.getEndDate())) {
            throw new IllegalArgumentException("Ngày bắt đầu bảo lưu phải nằm trong thời hạn gói tập");
        }
        boolean hasOpenRequest = holdRequestRepository
                .findBySubscriptionMemberIdOrderBySubmittedAtDesc(member.getId()).stream()
                .filter(existing -> existing.getSubscription().getId().equals(subscription.getId()))
                .anyMatch(existing -> existing.getStatus() == HoldRequestStatus.PENDING
                        || (existing.getStatus() == HoldRequestStatus.APPROVED
                        && !existing.isEndedEarly()
                        && !existing.getRequestedEndDate().isBefore(today)));
        if (hasOpenRequest) {
            throw new IllegalStateException(
                    "Gói tập đã có yêu cầu bảo lưu đang chờ duyệt");
        }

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

    @Transactional
    public HoldRequestResponse endHoldEarly(UUID memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hội viên"));
        LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
        List<HoldRequest> approvedOpenRequests = holdRequestRepository
                .findBySubscriptionMemberIdOrderBySubmittedAtDesc(memberId)
                .stream()
                .filter(item -> item.getStatus() == HoldRequestStatus.APPROVED)
                .filter(item -> !item.isEndedEarly())
                .toList();

        HoldRequest request = approvedOpenRequests.stream()
                .filter(item -> item.getSubscription().getStatus() == SubscriptionStatus.ON_HOLD)
                .filter(item -> !today.isAfter(item.getRequestedEndDate()))
                .findFirst()
                .or(() -> approvedOpenRequests.stream()
                        .filter(item -> !today.isAfter(item.getRequestedEndDate()))
                        .findFirst())
                .orElse(null);

        if (request != null) {
            request.endEarly(today, Instant.now());
            MemberSubscription sub = request.getSubscription();
            member.setMembershipEndDate(sub.getEndDate());
            subscriptionRepository.save(sub);
            memberRepository.save(member);
            holdRequestRepository.save(request);
            return HoldRequestResponse.from(request);
        }

        HoldRequest overdueOnHoldRequest = approvedOpenRequests.stream()
                .filter(item -> item.getSubscription().getStatus() == SubscriptionStatus.ON_HOLD)
                .findFirst()
                .orElse(null);
        if (overdueOnHoldRequest != null) {
            MemberSubscription sub = overdueOnHoldRequest.getSubscription();
            sub.finishApprovedHold();
            member.setMembershipEndDate(sub.getEndDate());
            subscriptionRepository.save(sub);
            memberRepository.save(member);
            return HoldRequestResponse.from(overdueOnHoldRequest);
        }

        throw new IllegalStateException("Hội viên không có gói tập đang trong thời gian bảo lưu");
    }
}
