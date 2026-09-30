package com.gymmanagement.api.auth.service;

import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.booking.entity.PTAvailability;
import com.gymmanagement.api.booking.repository.PTAvailabilityRepository;
import com.gymmanagement.api.member.entity.Gender;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.MembershipPackage;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import com.gymmanagement.api.trainer.entity.Trainer;
import com.gymmanagement.api.trainer.repository.TrainerRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile({"local", "dev"})
@ConditionalOnProperty(name = "auth.demo-seed.enabled", havingValue = "true")
@Order(2)
public class DemoGymDataSeeder implements ApplicationRunner {
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private final AppUserRepository users;
    private final MemberRepository members;
    private final TrainerRepository trainers;
    private final MembershipPackageRepository packages;
    private final MemberSubscriptionRepository subscriptions;
    private final PTAvailabilityRepository availabilities;

    public DemoGymDataSeeder(AppUserRepository users, MemberRepository members, TrainerRepository trainers,
            MembershipPackageRepository packages, MemberSubscriptionRepository subscriptions,
            PTAvailabilityRepository availabilities) {
        this.users = users;
        this.members = members;
        this.trainers = trainers;
        this.packages = packages;
        this.subscriptions = subscriptions;
        this.availabilities = availabilities;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AppUser admin = users.findByPhone("admin").orElseThrow();
        AppUser trainerAccount = users.findByPhone("0900000002").orElseThrow();
        AppUser memberAccount = users.findByPhone("0900000001").orElseThrow();

        Trainer trainer = trainers.findByAccountId(trainerAccount.getId()).orElseGet(() -> {
            Trainer value = new Trainer(trainerAccount, "PT-DEMO-01", LocalDate.now().minusYears(3),
                    "Tăng cơ, giảm mỡ", 5, "NASM Certified Personal Trainer",
                    "Đồng hành cùng hội viên xây dựng thói quen tập luyện bền vững.");
            value.setAvatarUrl("https://images.unsplash.com/photo-1571019613454-1cb2f99b2d8b?w=400");
            return trainers.save(value);
        });

        Member member = members.findByAccountId(memberAccount.getId()).orElseGet(() ->
                members.save(new Member("Hội viên Demo", memberAccount.getPhone(), memberAccount.getEmail(),
                        LocalDate.of(1998, 5, 20), Gender.MALE, null, "TP. Hồ Chí Minh", null, memberAccount)));

        MembershipPackage membershipPackage = packages.findByPackageCode("PT-DEMO")
                .orElseGet(() -> packages.save(new MembershipPackage("PT-DEMO", "Gói PT trải nghiệm",
                        "Gói tập mẫu có 20 buổi PT", 180, new BigDecimal("3990000"), 20, admin)));

        if (subscriptions.findByMemberIdOrderByStartDateDesc(member.getId()).isEmpty()) {
            subscriptions.save(new MemberSubscription(member, membershipPackage, admin,
                    LocalDate.now(), LocalDate.now().plusDays(180)));
        }

        LocalDate today = LocalDate.now(VIETNAM);
        for (int day = 1; day <= 28; day++) {
            LocalDate date = today.plusDays(day);
            if (date.getDayOfWeek().getValue() <= 6) {
                for (LocalTime time : List.of(LocalTime.of(7, 0), LocalTime.of(9, 0),
                        LocalTime.of(17, 0), LocalTime.of(19, 0))) {
                    var startAt = date.atTime(time).atZone(VIETNAM).toInstant();
                    if (!availabilities.existsByTrainerIdAndStartAt(trainer.getId(), startAt)) {
                        availabilities.save(new PTAvailability(trainer, startAt));
                    }
                }
            }
        }
    }
}
