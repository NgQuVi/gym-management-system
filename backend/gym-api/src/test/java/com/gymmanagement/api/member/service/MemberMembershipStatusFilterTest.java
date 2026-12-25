package com.gymmanagement.api.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymmanagement.api.admin.security.GymApiPrincipal;
import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.entity.UserRole;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.member.dto.MemberResponse;
import com.gymmanagement.api.member.entity.Gender;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.entity.MembershipStatus;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.membership.entity.HoldRequest;
import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.MembershipPackage;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.repository.HoldRequestRepository;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import java.time.Instant;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "spring.config.import=",
        "spring.profiles.active=test",
        "mail.delivery=console",
        "spring.datasource.url=jdbc:h2:mem:memberfiltertest;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "auth.demo-seed.enabled=false",
        "auth.bootstrap-admin.enabled=false"
})
class MemberMembershipStatusFilterTest {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired WebApplicationContext webApplicationContext;
    @Autowired EntityManager entityManager;
    @Autowired MemberService memberService;
    @Autowired AppUserRepository userRepository;
    @Autowired MemberRepository memberRepository;
    @Autowired MembershipPackageRepository packageRepository;
    @Autowired MemberSubscriptionRepository subscriptionRepository;
    @Autowired HoldRequestRepository holdRequestRepository;

    private MockMvc mvc;
    private AppUser adminAccount;
    private Member noPackageMember;
    private Member activeLongMember;
    private Member activeWithinSevenDaysMember;
    private Member onHoldMember;
    private Member expiredMember;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .build();
        LocalDate today = LocalDate.now(VIETNAM);

        adminAccount = new AppUser("0988000000", "admin.filter@gym.local", "hash", UserRole.ADMIN, false);
        adminAccount.setDisplayName("Admin Filter");
        userRepository.save(adminAccount);

        MembershipPackage pkg = packageRepository.save(new MembershipPackage(
                "PKG-FILTER-3M", "Gói 3 Tháng", "Gói kiểm thử lọc", 90,
                new BigDecimal("3000000"), 10, adminAccount));

        noPackageMember = createMember("Hội Viên Chưa Có Gói", "0988000001", "nopkg@gym.local");

        activeLongMember = createMember("Hội Viên Đang Tập Dài Hạn", "0988000002", "active1@gym.local");
        createSubscription(activeLongMember, pkg, today.minusDays(10), today.plusDays(80), SubscriptionStatus.ACTIVE);

        activeWithinSevenDaysMember = createMember("Hội Viên Còn 3 Ngày", "0988000003", "active2@gym.local");
        createSubscription(activeWithinSevenDaysMember, pkg, today.minusDays(87), today.plusDays(3), SubscriptionStatus.ACTIVE);

        onHoldMember = createMember("Hội Viên Đang Bảo Lưu", "0988000004", "onhold@gym.local");
        createSubscription(onHoldMember, pkg, today.minusDays(20), today.plusDays(240), SubscriptionStatus.ON_HOLD);

        expiredMember = createMember("Hội Viên Đã Hết Hạn", "0988000005", "expired@gym.local");
        createSubscription(expiredMember, pkg, today.minusDays(100), today.minusDays(10), SubscriptionStatus.EXPIRED);

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void filtersMembersByNoPackageActiveOnHoldAndExpired() {
        var pageReq = PageRequest.of(0, 20);

        var noPkgPage = memberService.findAll(null, null, MembershipStatus.NO_PACKAGE, pageReq);
        assertThat(noPkgPage.getContent())
                .extracting(MemberResponse::fullName)
                .containsExactly(noPackageMember.getFullName());
        assertThat(noPkgPage.getContent().get(0).membershipStatus()).isEqualTo(MembershipStatus.NO_PACKAGE);

        var activePage = memberService.findAll(null, null, MembershipStatus.ACTIVE, pageReq);
        assertThat(activePage.getContent())
                .extracting(MemberResponse::fullName)
                .containsExactly(activeLongMember.getFullName())
                .doesNotContain(onHoldMember.getFullName());
        assertThat(activePage.getContent())
                .allMatch(m -> m.membershipStatus() == MembershipStatus.ACTIVE);

        var expiringPage = memberService.findAll(null, null, MembershipStatus.EXPIRING_SOON, pageReq);
        assertThat(expiringPage.getContent())
                .extracting(MemberResponse::fullName)
                .containsExactly(activeWithinSevenDaysMember.getFullName());
        assertThat(expiringPage.getContent().get(0).membershipStatus()).isEqualTo(MembershipStatus.EXPIRING_SOON);

        var onHoldPage = memberService.findAll(null, null, MembershipStatus.ON_HOLD, pageReq);
        assertThat(onHoldPage.getContent())
                .extracting(MemberResponse::fullName)
                .containsExactly(onHoldMember.getFullName());
        assertThat(onHoldPage.getContent().get(0).membershipStatus()).isEqualTo(MembershipStatus.ON_HOLD);
        assertThat(onHoldPage.getContent().get(0).currentPackageStatus()).isEqualTo("ON_HOLD");

        var expiredPage = memberService.findAll(null, null, MembershipStatus.EXPIRED, pageReq);
        assertThat(expiredPage.getContent())
                .extracting(MemberResponse::fullName)
                .containsExactly(expiredMember.getFullName());
        assertThat(expiredPage.getContent().get(0).membershipStatus()).isEqualTo(MembershipStatus.EXPIRED);
    }

    @Test
    void rendersOnHoldAndExpiringSoonOptionsAndFiltersWebList() throws Exception {
        var auth = adminAuthentication();

        mvc.perform(get("/admin/members").with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"ON_HOLD\"")))
                .andExpect(content().string(containsString("Đang bảo lưu")))
                .andExpect(content().string(containsString("value=\"EXPIRING_SOON\"")))
                .andExpect(content().string(containsString("Sắp hết hạn")));

        mvc.perform(get("/admin/members")
                        .param("membershipStatus", "EXPIRING_SOON")
                        .with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hội Viên Còn 3 Ngày")))
                .andExpect(content().string(not(containsString("Hội Viên Đang Tập Dài Hạn"))));

        mvc.perform(get("/admin/members")
                        .param("membershipStatus", "ON_HOLD")
                        .with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hội Viên Đang Bảo Lưu")))
                .andExpect(content().string(not(containsString("Hội Viên Đang Tập Dài Hạn"))));

        mvc.perform(get("/admin/members")
                        .param("membershipStatus", "EXPIRED")
                        .with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Hội Viên Đã Hết Hạn")))
                .andExpect(content().string(containsString("membership-expired")));
    }

    @Test
    void detailPageHidesRenewalModalWhileOnHoldAndEndsLegacyOverwrittenHoldCleanly() throws Exception {
        var auth = adminAuthentication();
        LocalDate today = LocalDate.now(VIETNAM);
        MembershipPackage pkg1M = packageRepository.save(new MembershipPackage(
                "PKG-1M-TEST", "Gói 1 Tháng", "30 ngày", 30,
                new BigDecimal("1000000"), 0, adminAccount));

        Member skewedMember = createMember("Trần Khách Hàng", "0912345678", "khachhang@gym.local");
        LocalDate subStart = today.minusDays(15);
        LocalDate subEnd = subStart.plusDays(29);
        MemberSubscription sub = subscriptionRepository.save(new MemberSubscription(
                skewedMember, pkg1M, adminAccount, subStart, subEnd, SubscriptionStatus.ACTIVE));
        HoldRequest hold = new HoldRequest(
                sub, subStart.minusDays(1), subStart.plusMonths(6), "Bảo lưu gói cũ");
        hold.approve(null, "Đã duyệt", Instant.now(), subStart.minusDays(1));
        sub.finishApprovedHold();
        // Mô phỏng trạng thái DB cũ đã bị renew() reset frozenDaysTotal = 0 rồi bị chuyển ON_HOLD
        sub.renew(pkg1M, adminAccount, subStart, subEnd);
        sub.setStatus(SubscriptionStatus.ON_HOLD);
        subscriptionRepository.save(sub);
        holdRequestRepository.save(hold);
        skewedMember.setMembershipEndDate(subEnd);
        memberRepository.save(skewedMember);
        entityManager.flush();
        entityManager.clear();

        mvc.perform(get("/admin/members/" + skewedMember.getId()).with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Kết thúc bảo lưu sớm")))
                .andExpect(content().string(not(containsString("id=\"addSubscriptionModal\""))));

        mvc.perform(post("/admin/members/" + skewedMember.getId() + "/hold/end-early")
                        .with(authentication(auth))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/members/" + skewedMember.getId()))
                .andExpect(flash().attribute("successMessage",
                        "Đã kết thúc bảo lưu sớm và kích hoạt lại gói tập."));

        entityManager.flush();
        entityManager.clear();

        MemberSubscription updatedSub = subscriptionRepository.findById(sub.getId()).orElseThrow();
        Member updatedMember = memberRepository.findById(skewedMember.getId()).orElseThrow();
        assertThat(updatedSub.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(updatedSub.getFrozenDaysTotal()).isEqualTo(15);
        assertThat(updatedSub.getEndDate()).isEqualTo(subEnd.plusDays(15));
        assertThat(updatedMember.getMembershipEndDate()).isEqualTo(subEnd.plusDays(15));
    }

    private Member createMember(String fullName, String phone, String email) {
        AppUser acc = new AppUser(phone, email, "hash", UserRole.MEMBER, false);
        acc.setDisplayName(fullName);
        userRepository.save(acc);
        return memberRepository.save(new Member(
                fullName, phone, email, LocalDate.of(1999, 1, 1),
                Gender.MALE, null, "TP.HCM", null, acc));
    }

    private void createSubscription(
            Member member,
            MembershipPackage pkg,
            LocalDate startDate,
            LocalDate endDate,
            SubscriptionStatus status) {
        subscriptionRepository.save(new MemberSubscription(member, pkg, adminAccount, startDate, endDate, status));
        member.setMembershipEndDate(endDate);
        memberRepository.save(member);
    }

    private UsernamePasswordAuthenticationToken adminAuthentication() {
        GymApiPrincipal principal = new GymApiPrincipal(
                adminAccount.getId().toString(),
                "Admin Filter",
                adminAccount.getPhone(),
                adminAccount.getEmail(),
                "ADMIN",
                "token",
                "refresh");
        principal.setCredentialVersion(adminAccount.getCredentialVersion());
        return new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }
}
