package com.gymmanagement.api.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.entity.UserRole;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.booking.entity.AvailabilityStatus;
import com.gymmanagement.api.booking.entity.Booking;
import com.gymmanagement.api.booking.entity.BookingStatus;
import com.gymmanagement.api.booking.entity.PTAvailability;
import com.gymmanagement.api.booking.repository.BookingRepository;
import com.gymmanagement.api.booking.repository.PTAvailabilityRepository;
import com.gymmanagement.api.booking.service.BookingService;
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
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:booking_decision_test;MODE=MySQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "auth.demo-seed.enabled=false",
        "auth.bootstrap-admin.enabled=false",
        "chatbot.ai.enabled=false"
})
class BookingConcurrentDecisionTest {
    @Autowired private AppUserRepository users;
    @Autowired private MemberRepository members;
    @Autowired private TrainerRepository trainers;
    @Autowired private MembershipPackageRepository packages;
    @Autowired private MemberSubscriptionRepository subscriptions;
    @Autowired private PTAvailabilityRepository availabilities;
    @Autowired private BookingRepository bookings;
    @Autowired private BookingService bookingService;

    @Test
    void concurrentTrainerConfirmationAndMemberCancellationNeverLoseCancellation() throws Exception {
        AppUser admin = users.saveAndFlush(new AppUser("0901000000", "admin.race@test.local", "hash", UserRole.ADMIN, false));
        AppUser memberAccount = users.saveAndFlush(new AppUser("0901000001", "member.race@test.local", "hash", UserRole.MEMBER, false));
        AppUser trainerAccount = users.saveAndFlush(new AppUser("0901000002", "trainer.race@test.local", "hash", UserRole.TRAINER, false));
        Member member = members.saveAndFlush(new Member("Hội viên Race", memberAccount.getPhone(), memberAccount.getEmail(),
                LocalDate.of(2000, 1, 1), Gender.MALE, "019999999991", "TP.HCM", null, memberAccount));
        Trainer trainer = trainers.saveAndFlush(new Trainer(trainerAccount, "PT-RACE-" + UUID.randomUUID().toString().substring(0, 8),
                LocalDate.now(), "Gym", 3, "NASM", "Test"));
        MembershipPackage pkg = packages.saveAndFlush(new MembershipPackage(
                "PKG-RACE-" + UUID.randomUUID().toString().substring(0, 8),
                "Gói Race", "Test", 90, BigDecimal.valueOf(100_000), 50, admin));
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        MemberSubscription subscription = subscriptions.saveAndFlush(new MemberSubscription(
                member, pkg, admin, today.minusDays(1), today.plusDays(90)));

        try (var executor = Executors.newFixedThreadPool(2)) {
            for (int i = 0; i < 20; i++) {
                Instant startAt = Instant.now().plus(15, ChronoUnit.DAYS).plus(i, ChronoUnit.HOURS);
                PTAvailability slot = new PTAvailability(trainer, startAt);
                slot.setStatus(AvailabilityStatus.RESERVED);
                slot = availabilities.saveAndFlush(slot);
                Booking booking = bookings.saveAndFlush(new Booking(member, trainer, subscription, slot));
                UUID bookingId = booking.getId();
                UUID slotId = slot.getId();
                CountDownLatch start = new CountDownLatch(1);
                var confirm = executor.submit(() -> {
                    start.await();
                    try {
                        bookingService.confirm(trainerAccount.getId(), bookingId);
                    } catch (IllegalStateException expectedWhenCancelledFirst) {
                        return false;
                    }
                    return true;
                });
                var cancel = executor.submit(() -> {
                    start.await();
                    bookingService.cancelByMember(memberAccount.getId(), bookingId, "Hủy để kiểm thử");
                    return true;
                });
                start.countDown();
                confirm.get(15, TimeUnit.SECONDS);
                assertThat(cancel.get(15, TimeUnit.SECONDS)).isTrue();

                assertThat(bookings.findById(bookingId).orElseThrow().getStatus())
                        .isEqualTo(BookingStatus.CANCELLED_BY_MEMBER);
                assertThat(availabilities.findById(slotId).orElseThrow().getStatus())
                        .isEqualTo(AvailabilityStatus.AVAILABLE);
            }
            PTAvailability staleSlot = new PTAvailability(trainer, Instant.now().plus(40, ChronoUnit.DAYS));
            staleSlot.setStatus(AvailabilityStatus.RESERVED);
            staleSlot = availabilities.saveAndFlush(staleSlot);
            Booking staleBooking = bookings.saveAndFlush(new Booking(member, trainer, subscription, staleSlot));
            bookingService.cancelByMember(memberAccount.getId(), staleBooking.getId(), "Hủy trước khi PT duyệt");
            assertThatThrownBy(() -> bookingService.confirm(trainerAccount.getId(), staleBooking.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Yêu cầu không còn chờ xử lý");
        }
    }
}
