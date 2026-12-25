package com.gymmanagement.api.member.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.entity.UserRole;
import com.gymmanagement.api.member.entity.Gender;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.entity.MembershipStatus;
import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.MembershipPackage;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class MemberResponseStatusTest {
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));

    @Test
    void distinguishesActiveOnHoldAndExpiredSubscriptions() {
        AppUser admin = new AppUser("0900000099", "admin@test.local", "hash", UserRole.ADMIN, false);
        AppUser account = new AppUser("0900000001", "member@test.local", "hash", UserRole.MEMBER, false);
        Member member = new Member("Hội viên", account.getPhone(), account.getEmail(),
                LocalDate.of(2000, 1, 1), Gender.MALE, "012345678901", "TP.HCM", null, account);
        MembershipPackage pkg = new MembershipPackage("PKG-TEST", "Gói tập", "Test", 30,
                BigDecimal.valueOf(100_000), 0, admin);
        MemberSubscription subscription = new MemberSubscription(member, pkg, admin,
                TODAY.minusDays(1), TODAY.plusDays(30));

        assertThat(MemberResponse.from(member, subscription).membershipStatus())
                .isEqualTo(MembershipStatus.ACTIVE);
        subscription.setStatus(SubscriptionStatus.ON_HOLD);
        assertThat(MemberResponse.from(member, subscription).membershipStatus())
                .isEqualTo(MembershipStatus.ON_HOLD);

        member.setMembershipEndDate(TODAY.minusDays(1));
        assertThat(MemberResponse.from(member).membershipStatus())
                .isEqualTo(MembershipStatus.EXPIRED);
    }

    @Test
    void lastDayIsStillValidAndNextDayIsExpired() {
        AppUser account = new AppUser("0900000002", "today@test.local", "hash", UserRole.MEMBER, false);
        Member member = new Member("Hội viên", account.getPhone(), account.getEmail(),
                LocalDate.of(2000, 1, 1), Gender.MALE, "012345678902", "TP.HCM", null, account);
        member.setMembershipEndDate(TODAY);
        assertThat(MemberResponse.from(member).membershipStatus())
                .isEqualTo(MembershipStatus.EXPIRING_SOON);
        member.setMembershipEndDate(TODAY.minusDays(1));
        assertThat(MemberResponse.from(member).membershipStatus())
                .isEqualTo(MembershipStatus.EXPIRED);
    }
}
