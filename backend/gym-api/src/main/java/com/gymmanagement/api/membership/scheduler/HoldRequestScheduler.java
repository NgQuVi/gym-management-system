package com.gymmanagement.api.membership.scheduler;

import com.gymmanagement.api.membership.entity.HoldRequest;
import com.gymmanagement.api.membership.entity.HoldRequestStatus;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.repository.HoldRequestRepository;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.notification.service.NotificationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
public class HoldRequestScheduler {

    private final HoldRequestRepository holdRequestRepository;
    private final MemberSubscriptionRepository memberSubscriptionRepository;
    private final NotificationService notificationService;

    public HoldRequestScheduler(HoldRequestRepository holdRequestRepository,
                                MemberSubscriptionRepository memberSubscriptionRepository,
                                NotificationService notificationService) {
        this.holdRequestRepository = holdRequestRepository;
        this.memberSubscriptionRepository = memberSubscriptionRepository;
        this.notificationService = notificationService;
    }

    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    public void autoUnfreezeSubscriptions() {
        LocalDate today = LocalDate.now();
        // Since we don't have a direct query for expired approved requests, we need to add one in repository
        // Or we can query by APPROVED status and check dates
        List<HoldRequest> expiredRequests = holdRequestRepository.findByStatusOrderBySubmittedAtAsc(HoldRequestStatus.APPROVED).stream()
                .filter(req -> !req.getRequestedEndDate().isAfter(today))
                .toList();

        for (HoldRequest req : expiredRequests) {
            req.getSubscription().setStatus(SubscriptionStatus.ACTIVE);
            memberSubscriptionRepository.save(req.getSubscription());

            // Optionally, update request status to COMPLETED if that enum existed.
            // Since HoldRequestStatus doesn't have COMPLETED, we could leave it APPROVED or add COMPLETED.
            // Let's assume we leave it APPROVED as history, or add a boolean flag if needed.
            // For now, the un-freezing logic relies on modifying subscription status back to ACTIVE.

            String msg = "Thời gian bảo lưu của bạn đã kết thúc. Tài khoản đã được chuyển sang trạng thái Đang hoạt động.";
            notificationService.sendSystemNotification(req.getSubscription().getMember().getAccount(), "Kết thúc bảo lưu", msg);
        }
    }
}
