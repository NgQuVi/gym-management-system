package com.gymmanagement.api.attendance.service;

import com.gymmanagement.api.attendance.dto.OperationsDtos.LiveCheckInItem;
import com.gymmanagement.api.attendance.entity.CheckInMethod;
import com.gymmanagement.api.attendance.entity.CheckInRecord;
import com.gymmanagement.api.attendance.entity.QRCodeStatus;
import com.gymmanagement.api.attendance.entity.QRCodeToken;
import com.gymmanagement.api.attendance.repository.CheckInRecordRepository;
import com.gymmanagement.api.attendance.repository.QRCodeTokenRepository;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class QRCodeService {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int QR_VALID_SECONDS = 30; // Dynamic QR valid for 30 seconds

    private final QRCodeTokenRepository qrCodeTokenRepository;
    private final MemberRepository memberRepository;
    private final MemberSubscriptionRepository subscriptionRepository;
    private final CheckInRecordRepository checkInRecordRepository;

    public QRCodeService(
            QRCodeTokenRepository qrCodeTokenRepository,
            MemberRepository memberRepository,
            MemberSubscriptionRepository subscriptionRepository,
            CheckInRecordRepository checkInRecordRepository) {
        this.qrCodeTokenRepository = qrCodeTokenRepository;
        this.memberRepository = memberRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.checkInRecordRepository = checkInRecordRepository;
    }

    @Transactional
    public QRCodeResponse generateQRCode(UUID memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));

        if (!member.isActive()) {
            throw new IllegalStateException("Tài khoản hội viên đang bị khóa");
        }

        List<MemberSubscription> subscriptions = subscriptionRepository.findByMemberIdOrderByStartDateDesc(memberId);
        if (subscriptions.isEmpty()) {
            throw new IllegalStateException("Gói tập của bạn đã hết hạn hoặc không còn lượt sử dụng");
        }
        
        MemberSubscription subscription = subscriptions.get(0);
        if (subscription.getStatus() == SubscriptionStatus.ON_HOLD) {
            throw new IllegalStateException("Gói tập hiện đang được bảo lưu, vui lòng mở khóa để sử dụng");
        }

        LocalDate today = LocalDate.now(VIETNAM);
        if (subscription.getStatus() == SubscriptionStatus.EXPIRED || 
            today.isBefore(subscription.getStartDate()) || 
            today.isAfter(subscription.getEndDate())) {
            throw new IllegalStateException("Gói tập của bạn đã hết hạn hoặc không còn lượt sử dụng");
        }

        // Revoke all previous active tokens
        List<QRCodeToken> activeTokens = qrCodeTokenRepository.findByMemberIdAndStatus(memberId, QRCodeStatus.ACTIVE);
        for (QRCodeToken token : activeTokens) {
            token.markUsed(Instant.now()); // Or create a revoke method
        }
        qrCodeTokenRepository.saveAll(activeTokens);

        // Generate new token
        String tokenHash = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(QR_VALID_SECONDS);

        QRCodeToken newToken = new QRCodeToken(member, tokenHash, now, expiresAt);
        qrCodeTokenRepository.save(newToken);

        return new QRCodeResponse(tokenHash, expiresAt.toEpochMilli());
    }

    @Transactional
    public CheckInResult processTurnstileCheckIn(String tokenHash, String gate) {
        QRCodeToken token = qrCodeTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ResourceNotFoundException("QR Code không tồn tại"));

        Instant now = Instant.now();
        if (!token.isUsableAt(now)) {
            throw new IllegalStateException("Mã QR đã hết hạn, vui lòng làm mới mã");
        }

        Member member = token.getMember();
        if (!member.isActive()) {
            throw new IllegalStateException("Tài khoản hội viên đang bị khóa");
        }

        List<MemberSubscription> subscriptions = subscriptionRepository.findByMemberIdOrderByStartDateDesc(member.getId());
        if (subscriptions.isEmpty()) {
            throw new IllegalStateException("Gói tập của bạn đã hết hạn hoặc không còn lượt sử dụng");
        }
        
        MemberSubscription subscription = subscriptions.get(0);
        if (subscription.getStatus() == SubscriptionStatus.ON_HOLD) {
            throw new IllegalStateException("Gói tập hiện đang được bảo lưu, vui lòng mở khóa để sử dụng");
        }

        LocalDate today = LocalDate.now(VIETNAM);
        if (subscription.getStatus() == SubscriptionStatus.EXPIRED || 
            today.isBefore(subscription.getStartDate()) || 
            today.isAfter(subscription.getEndDate())) {
            throw new IllegalStateException("Gói tập của bạn đã hết hạn hoặc không còn lượt sử dụng");
        }

        // If member is already inside, this could be a check-out? Or reject?
        // Usually turnstile can handle both IN and OUT.
        Optional<CheckInRecord> activeCheckIn = checkInRecordRepository
                .findFirstByMemberIdAndCheckOutTimeIsNullOrderByCheckInTimeDesc(member.getId());

        boolean isCheckOut = activeCheckIn.isPresent();

        if (isCheckOut) {
            CheckInRecord record = activeCheckIn.get();
            record.checkOut(now);
            checkInRecordRepository.save(record);
            token.markUsed(now);
            qrCodeTokenRepository.save(token);
            return new CheckInResult(true, "Check-out thành công", member.getFullName(), isCheckOut);
        } else {
            String area = gate != null ? gate : "Cổng chính";
            CheckInRecord newRecord = new CheckInRecord(
                    member,
                    subscription,
                    token,
                    area,
                    "Khu vực tự động", // you can map gate to area if needed
                    now
            );
            // newRecord.setMethod(CheckInMethod.QR); // Wait CheckInRecord doesn't have setMethod, it sets in constructor?
            // Let's check CheckInRecord entity.
            
            checkInRecordRepository.save(newRecord);
            token.markUsed(now);
            qrCodeTokenRepository.save(token);
            return new CheckInResult(true, "Check-in thành công", member.getFullName(), isCheckOut);
        }
    }

    public record QRCodeResponse(String qrToken, long expiresAtTime) {}
    public record CheckInResult(boolean success, String message, String memberName, boolean isCheckOut) {}
}
