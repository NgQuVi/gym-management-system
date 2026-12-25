package com.gymmanagement.api.member;

import static org.assertj.core.api.Assertions.assertThat;

import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.entity.UserRole;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.member.entity.Gender;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.entity.MembershipStatus;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.member.service.MemberService;
import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.MembershipPackage;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import com.gymmanagement.api.membership.scheduler.HoldRequestScheduler;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:member_status_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "auth.demo-seed.enabled=false",
        "auth.bootstrap-admin.enabled=false",
        "chatbot.ai.enabled=false"
})
class MemberStatusIntegrationTest {
    @Autowired private AppUserRepository users;
    @Autowired private MemberRepository members;
    @Autowired private MembershipPackageRepository packages;
    @Autowired private MemberSubscriptionRepository subscriptions;
    @Autowired private MemberService memberService;
    @Autowired private HoldRequestScheduler scheduler;

    @Test
    void listAndDetailDistinguishActiveOnHoldAndExpiredMembers() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        AppUser admin = users.saveAndFlush(new AppUser("0902000000", "admin.membership@test.local", "hash", UserRole.ADMIN, false));
        MembershipPackage pkg = packages.saveAndFlush(new MembershipPackage(
                "PKG-STATUS-" + UUID.randomUUID().toString().substring(0, 8),
                "Gói trạng thái", "Test", 90, BigDecimal.valueOf(100_000), 0, admin));
        Member active = createMember("0902000001", "active", "019999999901", admin, pkg,
                today.plusDays(30), SubscriptionStatus.ACTIVE);
        Member onHold = createMember("0902000002", "onhold", "019999999902", admin, pkg,
                today.plusDays(30), SubscriptionStatus.ON_HOLD);
        Member expired = createMember("0902000003", "expired", "019999999903", admin, pkg,
                today.minusDays(1), SubscriptionStatus.EXPIRED);

        Map<UUID, MembershipStatus> statuses = memberService.findAll(null, null, null, PageRequest.of(0, 20))
                .stream().collect(Collectors.toMap(item -> item.id(), item -> item.membershipStatus()));
        assertThat(statuses).containsEntry(active.getId(), MembershipStatus.ACTIVE)
                .containsEntry(onHold.getId(), MembershipStatus.ON_HOLD)
                .containsEntry(expired.getId(), MembershipStatus.EXPIRED);
        assertThat(memberService.findById(expired.getId()).membershipStatus())
                .isEqualTo(MembershipStatus.EXPIRED);
        assertThat(memberService.findAll(null, null, MembershipStatus.ON_HOLD, PageRequest.of(0, 20))
                .stream().map(item -> item.id())).containsExactly(onHold.getId());
    }

    @Test
    void subscriptionRemainsActiveOnItsEndDateAndExpiresTheFollowingDay() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        AppUser admin = users.saveAndFlush(new AppUser("0902000010", "admin.boundary@test.local", "hash", UserRole.ADMIN, false));
        MembershipPackage pkg = packages.saveAndFlush(new MembershipPackage(
                "PKG-BOUNDARY-" + UUID.randomUUID().toString().substring(0, 8),
                "Gói hết hạn", "Test", 30, BigDecimal.valueOf(100_000), 0, admin));
        Member member = createMember("0902000011", "boundary", "019999999911", admin, pkg,
                today, SubscriptionStatus.ACTIVE);
        UUID subscriptionId = subscriptions.findByMemberIdOrderByStartDateDesc(member.getId()).getFirst().getId();

        scheduler.updateHoldStatuses(today);
        assertThat(subscriptions.findById(subscriptionId).orElseThrow().getStatus())
                .isEqualTo(SubscriptionStatus.ACTIVE);
        scheduler.updateHoldStatuses(today.plusDays(1));
        assertThat(subscriptions.findById(subscriptionId).orElseThrow().getStatus())
                .isEqualTo(SubscriptionStatus.EXPIRED);
    }

    private Member createMember(String phone, String name, String citizenId, AppUser admin,
            MembershipPackage pkg, LocalDate endDate, SubscriptionStatus status) {
        AppUser account = users.saveAndFlush(new AppUser(phone, name + "@test.local", "hash", UserRole.MEMBER, false));
        Member member = new Member(name, phone, account.getEmail(), LocalDate.of(2000, 1, 1),
                Gender.MALE, citizenId, "TP.HCM", null, account);
        member.setMembershipEndDate(endDate);
        member = members.saveAndFlush(member);
        subscriptions.saveAndFlush(new MemberSubscription(member, pkg, admin,
                endDate.minusDays(30), endDate, status));
        return member;
    }
}
