package com.gymmanagement.api.membership.service;

import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.membership.dto.MemberSubscriptionResponse;
import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.MembershipPackage;
import com.gymmanagement.api.membership.entity.PackageStatus;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import com.gymmanagement.api.notification.service.NotificationService;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberSubscriptionService {
    private final MemberSubscriptionRepository subscriptionRepository;
    private final MemberRepository memberRepository;
    private final MembershipPackageRepository packageRepository;
    private final NotificationService notificationService;

    public MemberSubscriptionService(
            MemberSubscriptionRepository subscriptionRepository,
            MemberRepository memberRepository,
            MembershipPackageRepository packageRepository,
            NotificationService notificationService) {
        this.subscriptionRepository = subscriptionRepository;
        this.memberRepository = memberRepository;
        this.packageRepository = packageRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<MemberSubscriptionResponse> findAllByMember(UUID memberId) {
        List<MemberSubscription> current = subscriptionRepository
                .findByMemberIdAndStatusInOrderByEndDateDesc(
                        memberId, List.of(SubscriptionStatus.ACTIVE, SubscriptionStatus.ON_HOLD));
        MemberSubscription selected = current.stream()
                .filter(item -> item.getStatus() == SubscriptionStatus.ON_HOLD)
                .findFirst()
                .orElseGet(() -> current.stream().findFirst().orElse(null));
        if (selected == null) {
            selected = subscriptionRepository.findByMemberIdOrderByStartDateDesc(memberId)
                    .stream().findFirst().orElse(null);
        }
        return selected == null ? List.of() : List.of(MemberSubscriptionResponse.from(selected));
    }

    @Transactional(readOnly = true)
    public Optional<MemberSubscriptionResponse> findActiveByMember(UUID memberId) {
        List<MemberSubscription> subscriptions = subscriptionRepository
                .findByMemberIdAndStatusInOrderByEndDateDesc(
                        memberId, List.of(SubscriptionStatus.ACTIVE, SubscriptionStatus.ON_HOLD));
        return subscriptions.stream()
                .filter(item -> item.getStatus() == SubscriptionStatus.ON_HOLD)
                .findFirst()
                .or(() -> subscriptions.stream().findFirst())
                .map(MemberSubscriptionResponse::from);
    }

    @Transactional
    public MemberSubscriptionResponse createSubscription(
            UUID memberId,
            UUID packageId,
            LocalDate startDate,
            AppUser createdBy) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin hội viên"));

        MembershipPackage pkg = packageRepository.findById(packageId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy gói tập"));

        if (pkg.getStatus() != PackageStatus.ACTIVE) {
            throw new IllegalStateException("Gói tập này hiện không ở trạng thái hoạt động");
        }

        LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
        LocalDate effectiveStartDate = startDate != null ? startDate : today;
        LocalDate endDate = effectiveStartDate.plusDays(pkg.getDurationDays() - 1L);

        List<MemberSubscription> memberSubscriptions =
                subscriptionRepository.findByMemberIdOrderByStartDateDesc(memberId);
        MemberSubscription subscription = memberSubscriptions.stream().findFirst().orElse(null);
        if (subscription == null) {
            subscription = new MemberSubscription(
                    member, pkg, createdBy, effectiveStartDate, endDate, SubscriptionStatus.ACTIVE);
        } else {
            subscription.renew(pkg, createdBy, effectiveStartDate, endDate);
        }

        MemberSubscription selected = subscription;
        memberSubscriptions.stream()
                .filter(item -> !item.getId().equals(selected.getId()))
                .filter(item -> item.getStatus() == SubscriptionStatus.ACTIVE
                        || item.getStatus() == SubscriptionStatus.ON_HOLD
                        || item.getStatus() == SubscriptionStatus.SCHEDULED)
                .forEach(item -> item.setStatus(SubscriptionStatus.CANCELLED));

        subscription = subscriptionRepository.save(subscription);
        member.setMembershipEndDate(endDate);
        memberRepository.save(member);
        notificationService.sendSystemNotification(
                member.getAccount(),
                "Đăng ký gói tập thành công",
                String.format(
                        "Bạn đã đăng ký thành công gói %s. Thời hạn sử dụng từ %s đến %s.",
                        pkg.getName(), effectiveStartDate, endDate));

        return MemberSubscriptionResponse.from(subscription);
    }

    @Transactional
    public MemberSubscriptionResponse cancelSubscription(UUID memberId, UUID subscriptionId) {
        MemberSubscription subscription = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy gói tập"));

        if (!subscription.getMember().getId().equals(memberId)) {
            throw new IllegalStateException("Không có quyền hủy gói tập của hội viên khác");
        }

        subscription.cancel();
        subscription = subscriptionRepository.save(subscription);

        // Update member's membership end date if the cancelled one was their active one
        Member member = subscription.getMember();
        if (member.getMembershipEndDate() != null && (member.getMembershipEndDate().isEqual(subscription.getEndDate()) || member.getMembershipEndDate().isAfter(subscription.getEndDate()))) {
            // Simply set to now, or let a recalculation handle it. For simplicity, set to now.
            member.setMembershipEndDate(LocalDate.now());
            memberRepository.save(member);
        }

        return MemberSubscriptionResponse.from(subscription);
    }
}
