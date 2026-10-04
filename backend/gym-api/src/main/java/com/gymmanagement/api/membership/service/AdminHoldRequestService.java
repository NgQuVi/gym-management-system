package com.gymmanagement.api.membership.service;

import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.membership.dto.HoldRequestResponse;
import com.gymmanagement.api.membership.dto.RejectHoldRequestRequest;
import com.gymmanagement.api.membership.entity.HoldRequest;
import com.gymmanagement.api.membership.entity.HoldRequestStatus;
import com.gymmanagement.api.membership.repository.HoldRequestRepository;
import com.gymmanagement.api.shared.exception.ResourceNotFoundException;
import com.gymmanagement.api.notification.service.NotificationService;
import com.gymmanagement.api.staff.entity.Admin;
import com.gymmanagement.api.staff.repository.AdminRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class AdminHoldRequestService {
    private final HoldRequestRepository holdRequestRepository;
    private final AdminRepository adminRepository;
    private final MemberRepository memberRepository;
    private final NotificationService notificationService;

    public AdminHoldRequestService(HoldRequestRepository holdRequestRepository,
                                   AdminRepository adminRepository,
                                   MemberRepository memberRepository,
                                   NotificationService notificationService) {
        this.holdRequestRepository = holdRequestRepository;
        this.adminRepository = adminRepository;
        this.memberRepository = memberRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public Page<HoldRequestResponse> getPendingRequests(Pageable pageable) {
        return holdRequestRepository.findByStatus(HoldRequestStatus.PENDING, pageable)
                .map(HoldRequestResponse::from);
    }

    @Transactional
    public void approveRequest(UUID requestId, UUID currentAccountId) {
        HoldRequest request = holdRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Hold request not found"));
        
        Admin admin = adminRepository.findByAccountId(currentAccountId).orElse(null);

        request.approve(admin, "Approved via Admin Portal", Instant.now());
        holdRequestRepository.save(request);

        Member member = request.getSubscription().getMember();
        member.setActive(false);
        memberRepository.save(member);

        String message = String.format("Yêu cầu bảo lưu tài khoản từ %s đến %s của bạn đã được duyệt.",
                request.getRequestedStartDate(), request.getRequestedEndDate());
        notificationService.sendSystemNotification(member.getAccount(), "Phê duyệt bảo lưu", message);
    }

    @Transactional
    public void rejectRequest(UUID requestId, RejectHoldRequestRequest dto, UUID currentAccountId) {
        HoldRequest request = holdRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Hold request not found"));
        
        Admin admin = adminRepository.findByAccountId(currentAccountId).orElse(null);

        request.reject(admin, dto.rejectReason(), Instant.now());
        holdRequestRepository.save(request);

        String message = "Yêu cầu bảo lưu bị từ chối. Lý do: " + dto.rejectReason();
        notificationService.sendSystemNotification(request.getSubscription().getMember().getAccount(), "Từ chối bảo lưu", message);
    }
}

