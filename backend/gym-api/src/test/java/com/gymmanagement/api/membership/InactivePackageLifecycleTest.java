package com.gymmanagement.api.membership;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gymmanagement.api.attendance.entity.CheckInRecord;
import com.gymmanagement.api.attendance.entity.QRCodeStatus;
import com.gymmanagement.api.attendance.entity.QRCodeToken;
import com.gymmanagement.api.attendance.repository.CheckInRecordRepository;
import com.gymmanagement.api.attendance.repository.QRCodeTokenRepository;
import com.gymmanagement.api.attendance.repository.TrainerCheckInRecordRepository;
import com.gymmanagement.api.attendance.repository.TrainerQRCodeTokenRepository;
import com.gymmanagement.api.attendance.service.QRCodeService;
import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.entity.UserRole;
import com.gymmanagement.api.member.entity.Gender;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.membership.controller.MembershipPackageController;
import com.gymmanagement.api.membership.dto.MembershipPackageResponse;
import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.MembershipPackage;
import com.gymmanagement.api.membership.entity.PackageStatus;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import com.gymmanagement.api.membership.service.MemberSubscriptionService;
import com.gymmanagement.api.membership.service.MembershipPackageService;
import com.gymmanagement.api.notification.service.NotificationService;
import com.gymmanagement.api.trainer.repository.TrainerRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

class InactivePackageLifecycleTest {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    @Test
    void memberRoleReceivesOnlyActivePackagesWhileAdminAndReceptionistReceiveAll() {
        MembershipPackageService packageService = mock(MembershipPackageService.class);
        MembershipPackageController controller = new MembershipPackageController(packageService);

        MembershipPackageResponse activePkg = new MembershipPackageResponse(
                UUID.randomUUID(), "PKG-ACTIVE", "Gói Đang Bán", "Mô tả",
                30, new BigDecimal("500000"), 0, PackageStatus.ACTIVE, Instant.now());
        MembershipPackageResponse inactivePkg = new MembershipPackageResponse(
                UUID.randomUUID(), "PKG-1", "Gói 1", "Tạm ngưng kinh doanh",
                30, new BigDecimal("500000"), 0, PackageStatus.INACTIVE, Instant.now());

        when(packageService.findActive()).thenReturn(List.of(activePkg));
        when(packageService.findAll()).thenReturn(List.of(activePkg, inactivePkg));

        var memberAuth = new UsernamePasswordAuthenticationToken(
                UUID.randomUUID().toString(), null, List.of(new SimpleGrantedAuthority("ROLE_MEMBER")));
        var adminAuth = new UsernamePasswordAuthenticationToken(
                UUID.randomUUID().toString(), null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        var receptionistAuth = new UsernamePasswordAuthenticationToken(
                UUID.randomUUID().toString(), null, List.of(new SimpleGrantedAuthority("ROLE_RECEPTIONIST")));

        assertThat(controller.findAll(memberAuth))
                .containsExactly(activePkg)
                .doesNotContain(inactivePkg);
        assertThat(controller.findAll(adminAuth))
                .containsExactly(activePkg, inactivePkg);
        assertThat(controller.findAll(receptionistAuth))
                .containsExactly(activePkg, inactivePkg);
    }

    @Test
    void memberWithActiveSubscriptionContinuesReceivingAndScanningQrWhenPackageIsSuspended() {
        LocalDate today = LocalDate.now(VIETNAM);
        UUID accountId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        AppUser adminAccount = new AppUser("0999999999", "admin@example.com", "hashed", UserRole.ADMIN, false);
        AppUser memberAccount = new AppUser("0901234567", "membera@example.com", "hashed", UserRole.MEMBER, false);
        ReflectionTestUtils.setField(memberAccount, "id", accountId);

        Member memberA = new Member(
                "Member A",
                "0901234567",
                "membera@example.com",
                LocalDate.of(1999, 1, 1),
                Gender.MALE,
                null,
                null,
                null,
                memberAccount);
        ReflectionTestUtils.setField(memberA, "id", memberId);

        MembershipPackage package1 = new MembershipPackage(
                "PKG-1",
                "Gói 1",
                "Gói tập 1 tháng",
                30,
                new BigDecimal("500000"),
                0,
                adminAccount);

        // Member A has worked out 20 days out of 30 days (10 days left)
        MemberSubscription activeSub = new MemberSubscription(
                memberA,
                package1,
                adminAccount,
                today.minusDays(20),
                today.plusDays(9),
                SubscriptionStatus.ACTIVE);

        // Admin temporarily suspends selling Package "1"
        package1.setStatus(PackageStatus.INACTIVE);

        QRCodeTokenRepository qrTokenRepo = mock(QRCodeTokenRepository.class);
        TrainerQRCodeTokenRepository trainerQrRepo = mock(TrainerQRCodeTokenRepository.class);
        MemberRepository memberRepo = mock(MemberRepository.class);
        MemberSubscriptionRepository subRepo = mock(MemberSubscriptionRepository.class);
        CheckInRecordRepository checkInRepo = mock(CheckInRecordRepository.class);
        TrainerRepository trainerRepo = mock(TrainerRepository.class);
        TrainerCheckInRecordRepository trainerCheckInRepo = mock(TrainerCheckInRecordRepository.class);

        AtomicReference<QRCodeToken> savedTokenRef = new AtomicReference<>();
        when(memberRepo.findByAccountId(accountId)).thenReturn(Optional.of(memberA));
        when(subRepo.findByMemberIdOrderByStartDateDesc(memberId)).thenReturn(List.of(activeSub));
        when(qrTokenRepo.findByMemberIdAndStatus(memberId, QRCodeStatus.ACTIVE)).thenReturn(List.of());
        when(qrTokenRepo.save(any(QRCodeToken.class))).thenAnswer(invocation -> {
            QRCodeToken token = invocation.getArgument(0);
            savedTokenRef.set(token);
            return token;
        });
        when(checkInRepo.findByMemberIdAndCheckOutTimeIsNullOrderByCheckInTimeDesc(memberId))
                .thenReturn(List.of());
        when(checkInRepo.save(any(CheckInRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));

        QRCodeService qrCodeService = new QRCodeService(
                qrTokenRepo, trainerQrRepo, memberRepo, subRepo, checkInRepo, trainerRepo, trainerCheckInRepo);

        QRCodeService.QRCodeResponse qrResponse = qrCodeService.generateQRCode(accountId);
        assertThat(qrResponse.qrToken()).isNotBlank();
        assertThat(savedTokenRef.get()).isNotNull();

        when(qrTokenRepo.findByTokenHash(qrResponse.qrToken()))
                .thenReturn(Optional.of(savedTokenRef.get()));

        QRCodeService.CheckInResult scanResult =
                qrCodeService.processTurnstileCheckIn(qrResponse.qrToken(), "Cổng chính");
        assertThat(scanResult.success()).isTrue();
        assertThat(scanResult.accessGranted()).isTrue();
        assertThat(scanResult.isCheckOut()).isFalse();
    }

    @Test
    void memberCannotGenerateQrOnceSuspendedPackageSubscriptionExpires() {
        LocalDate today = LocalDate.now(VIETNAM);
        UUID accountId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        AppUser adminAccount = new AppUser("0999999999", "admin@example.com", "hashed", UserRole.ADMIN, false);
        AppUser memberAccount = new AppUser("0901234567", "membera@example.com", "hashed", UserRole.MEMBER, false);
        ReflectionTestUtils.setField(memberAccount, "id", accountId);

        Member memberA = new Member(
                "Member A", "0901234567", "membera@example.com",
                LocalDate.of(1999, 1, 1), Gender.MALE, null, null, null, memberAccount);
        ReflectionTestUtils.setField(memberA, "id", memberId);

        MembershipPackage package1 = new MembershipPackage(
                "PKG-1", "Gói 1", "Gói tập 1 tháng", 30, new BigDecimal("500000"), 0, adminAccount);
        package1.setStatus(PackageStatus.INACTIVE);

        MemberSubscription expiredSub = new MemberSubscription(
                memberA, package1, adminAccount,
                today.minusDays(30), today.minusDays(1), SubscriptionStatus.EXPIRED);

        QRCodeTokenRepository qrTokenRepo = mock(QRCodeTokenRepository.class);
        MemberRepository memberRepo = mock(MemberRepository.class);
        MemberSubscriptionRepository subRepo = mock(MemberSubscriptionRepository.class);
        when(memberRepo.findByAccountId(accountId)).thenReturn(Optional.of(memberA));
        when(subRepo.findByMemberIdOrderByStartDateDesc(memberId)).thenReturn(List.of(expiredSub));

        QRCodeService qrCodeService = new QRCodeService(
                qrTokenRepo,
                mock(TrainerQRCodeTokenRepository.class),
                memberRepo,
                subRepo,
                mock(CheckInRecordRepository.class),
                mock(TrainerRepository.class),
                mock(TrainerCheckInRecordRepository.class));

        assertThatThrownBy(() -> qrCodeService.generateQRCode(accountId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Hội viên chưa có gói tập đang hoạt động để tạo mã ra vào");
    }

    @Test
    void adminAndReceptionistCannotRenewInactivePackage() {
        LocalDate today = LocalDate.now(VIETNAM);
        UUID memberId = UUID.randomUUID();
        UUID packageId = UUID.randomUUID();

        AppUser staffAccount = new AppUser("0988888888", "staff@example.com", "hashed", UserRole.RECEPTIONIST, false);
        AppUser memberAccount = new AppUser("0901234567", "membera@example.com", "hashed", UserRole.MEMBER, false);
        Member memberA = new Member(
                "Member A", "0901234567", "membera@example.com",
                LocalDate.of(1999, 1, 1), Gender.MALE, null, null, null, memberAccount);
        ReflectionTestUtils.setField(memberA, "id", memberId);

        MembershipPackage package1 = new MembershipPackage(
                "PKG-1", "Gói 1", "Gói tập 1 tháng", 30, new BigDecimal("500000"), 0, staffAccount);
        ReflectionTestUtils.setField(package1, "id", packageId);
        package1.setStatus(PackageStatus.INACTIVE);

        MemberSubscriptionRepository subRepo = mock(MemberSubscriptionRepository.class);
        MemberRepository memberRepo = mock(MemberRepository.class);
        MembershipPackageRepository pkgRepo = mock(MembershipPackageRepository.class);
        NotificationService notificationService = mock(NotificationService.class);

        when(memberRepo.findById(memberId)).thenReturn(Optional.of(memberA));
        when(pkgRepo.findById(packageId)).thenReturn(Optional.of(package1));

        MemberSubscriptionService subscriptionService = new MemberSubscriptionService(
                subRepo, memberRepo, pkgRepo, notificationService);

        assertThatThrownBy(() -> subscriptionService.createSubscription(memberId, packageId, today, staffAccount))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Gói tập này hiện không ở trạng thái hoạt động");

        verify(subRepo, never()).save(any());
    }
}
