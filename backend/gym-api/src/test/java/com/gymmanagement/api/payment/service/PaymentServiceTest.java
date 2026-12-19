package com.gymmanagement.api.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.entity.UserRole;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.member.entity.Gender;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.MembershipPackage;
import com.gymmanagement.api.membership.entity.PackageStatus;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import com.gymmanagement.api.notification.service.NotificationService;
import com.gymmanagement.api.payment.config.PaymentConfig;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;

class PaymentServiceTest {

    private PaymentConfig paymentConfig;
    private MemberSubscriptionRepository subscriptionRepository;
    private MembershipPackageRepository packageRepository;
    private MemberRepository memberRepository;
    private AppUserRepository userRepository;
    private NotificationService notificationService;
    private PaymentService paymentService;

    private UUID accountId;
    private UUID memberId;
    private UUID packageId;
    private AppUser memberAccount;
    private Member member;
    private MembershipPackage membershipPackage;

    @BeforeEach
    void setUp() {
        paymentConfig = new PaymentConfig();
        paymentConfig.setTmnCode("DEMO_TMN");
        paymentConfig.setHashSecret("DEMO_HASH_SECRET_KEY_1234567890");
        paymentConfig.setPayUrl("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html");
        paymentConfig.setReturnUrl("http://localhost:8080/api/v1/payments/vnpay/return");

        subscriptionRepository = mock(MemberSubscriptionRepository.class);
        packageRepository = mock(MembershipPackageRepository.class);
        memberRepository = mock(MemberRepository.class);
        userRepository = mock(AppUserRepository.class);
        notificationService = mock(NotificationService.class);

        paymentService = new PaymentService(
                paymentConfig,
                subscriptionRepository,
                packageRepository,
                memberRepository,
                userRepository,
                notificationService);

        accountId = UUID.randomUUID();
        memberId = UUID.randomUUID();
        packageId = UUID.randomUUID();

        memberAccount = new AppUser("0901234567", "membera@example.com", "hashed", UserRole.MEMBER, false);
        ReflectionTestUtils.setField(memberAccount, "id", accountId);

        member = new Member(
                "Hội viên A",
                "0901234567",
                "membera@example.com",
                LocalDate.of(1998, 5, 10),
                Gender.MALE,
                null,
                null,
                null,
                memberAccount);
        ReflectionTestUtils.setField(member, "id", memberId);

        AppUser adminAccount = new AppUser("0999999999", "admin@example.com", "hashed", UserRole.ADMIN, false);
        membershipPackage = new MembershipPackage(
                "PKG-1M",
                "Gói 1",
                "Gói tập 1 tháng",
                30,
                new BigDecimal("500000"),
                0,
                adminAccount);
        ReflectionTestUtils.setField(membershipPackage, "id", packageId);

        when(memberRepository.findByAccountId(accountId)).thenReturn(Optional.of(member));
        when(packageRepository.findById(packageId)).thenReturn(Optional.of(membershipPackage));
        when(userRepository.findById(accountId)).thenReturn(Optional.of(memberAccount));
    }

    @Test
    void rejectsCreatingPaymentUrlWhenPackageIsInactive() {
        membershipPackage.setStatus(PackageStatus.INACTIVE);
        MockHttpServletRequest request = new MockHttpServletRequest();

        assertThatThrownBy(() -> paymentService.createPaymentUrl(packageId, accountId, request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Gói tập này hiện đang tạm ngưng kinh doanh, không thể đăng ký hoặc gia hạn");

        verify(subscriptionRepository, never()).save(any());
        verify(subscriptionRepository, never()).delete(any());
    }

    @Test
    void createsPaymentUrlWhenPackageIsActive() {
        membershipPackage.setStatus(PackageStatus.ACTIVE);
        when(subscriptionRepository.findByMemberIdOrderByStartDateDesc(memberId)).thenReturn(List.of());
        UUID pendingId = UUID.randomUUID();
        when(subscriptionRepository.save(any(MemberSubscription.class))).thenAnswer(invocation -> {
            MemberSubscription saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", pendingId);
            return saved;
        });

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");

        String url = paymentService.createPaymentUrl(packageId, accountId, request);

        assertThat(url)
                .startsWith("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?")
                .contains("vnp_TxnRef=" + pendingId.toString().replace("-", ""))
                .contains("vnp_SecureHash=");
        verify(subscriptionRepository).save(any(MemberSubscription.class));
    }
}
