package com.gymmanagement.api.chat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymmanagement.api.membership.entity.MembershipPackage;
import com.gymmanagement.api.membership.entity.PackageStatus;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import com.gymmanagement.api.trainer.repository.TrainerRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AppGuidePackageRecommendationTest {
    @Test
    void recommendsRealPackagesAndKeepsPackageActionForGuestAndMember() throws Exception {
        var packages = mock(MembershipPackageRepository.class);
        var basic = mock(MembershipPackage.class);
        when(basic.getName()).thenReturn("Gói cơ bản");
        when(basic.getPrice()).thenReturn(BigDecimal.valueOf(500_000));
        when(basic.getDurationDays()).thenReturn(30);
        when(basic.getPtSessionsIncluded()).thenReturn(0);
        var premium = mock(MembershipPackage.class);
        when(premium.getName()).thenReturn("Gói PT");
        when(premium.getPrice()).thenReturn(BigDecimal.valueOf(1_500_000));
        when(premium.getDurationDays()).thenReturn(90);
        when(premium.getPtSessionsIncluded()).thenReturn(4);
        when(packages.findByStatusOrderByNameAsc(PackageStatus.ACTIVE)).thenReturn(List.of(premium, basic));
        var guide = new AppGuideService(new ObjectMapper(), null, "unused", packages,
                mock(TrainerRepository.class), true, false);
        guide.load();

        for (var question : List.of("gói tập nào là rẻ nhất", "tôi là người mới nên tập gói nào để hiệu quả",
                "có gói nào cho học sinh sinh viên không", "tôi quay lại tập sau 3 tháng nên chọn gói tập nào")) {
            var reply = guide.answer(question, "MEMBER");
            assertThat(reply.answer()).contains("Gói cơ bản", "500");
            assertThat(reply.actions()).extracting(AppGuideService.Action::routeKey)
                    .containsExactly("VIEW_PACKAGES");
        }
        var guest = guide.answer("các gói tập của phòng gym này là gì", "GUEST");
        assertThat(guest.answer()).contains("Gói cơ bản", "Gói PT");
        assertThat(guest.actions()).extracting(AppGuideService.Action::routeKey)
                .containsExactly("VIEW_PACKAGES");
        var cheap = guide.answer("Gói tập rẻ nhất là gói nào?", "GUEST");
        assertThat(cheap.answer()).contains("Gói cơ bản", "500").doesNotContain("Giá cụ thể được hiển thị");
        var followUp = guide.answer("Còn giá bao nhiêu?", "GUEST", List.of(
                new AppGuideService.HistoryItem("user", "Gói tập nào rẻ nhất?"),
                new AppGuideService.HistoryItem("model", cheap.answer())));
        assertThat(followUp.answer()).contains("Gói cơ bản", "500");
        assertThat(followUp.actions()).extracting(AppGuideService.Action::routeKey)
                .containsExactly("VIEW_PACKAGES");
        var budget = guide.answer("Tôi có 500k, nên chọn gói tập nào?", "GUEST");
        assertThat(budget.answer()).contains("Gói cơ bản").doesNotContain("Gói PT");
        assertThat(budget.actions()).extracting(AppGuideService.Action::routeKey).containsExactly("VIEW_PACKAGES");
        var tooLow = guide.answer("Ngân sách 100 nghìn chọn gói nào?", "GUEST");
        assertThat(tooLow.answer()).contains("chưa có gói tập", "ngân sách");
        var decimalMillions = guide.answer("Ngân sách 1,5 triệu chọn gói nào?", "GUEST");
        assertThat(decimalMillions.answer()).contains("Gói cơ bản", "Gói PT");
        var dottedAmount = guide.answer("Gói tập nào trong tầm 500.000 đồng?", "GUEST");
        assertThat(dottedAmount.answer()).contains("Gói cơ bản").doesNotContain("Gói PT");
        var withPt = guide.answer("Có gói tập kèm PT không?", "GUEST");
        assertThat(withPt.answer()).contains("Gói PT").doesNotContain("• Gói cơ bản");
        var comparison = guide.answer("So sánh Gói cơ bản và Gói PT khác nhau thế nào?", "GUEST");
        assertThat(comparison.answer()).contains("Gói cơ bản", "Gói PT", "500", "1.500");
        assertThat(comparison.actions()).extracting(AppGuideService.Action::routeKey)
                .containsExactly("VIEW_PACKAGES");
    }

    @Test
    void explainsWhenRequestedShortTermPackageIsUnavailable() throws Exception {
        var packages = mock(MembershipPackageRepository.class);
        var yearly = mock(MembershipPackage.class);
        when(yearly.getName()).thenReturn("Gói năm");
        when(yearly.getPrice()).thenReturn(BigDecimal.valueOf(10_000_000));
        when(yearly.getDurationDays()).thenReturn(365);
        when(packages.findByStatusOrderByNameAsc(PackageStatus.ACTIVE)).thenReturn(List.of(yearly));
        var guide = new AppGuideService(new ObjectMapper(), null, "unused", packages,
                mock(TrainerRepository.class), true, false);
        guide.load();
        var reply = guide.answer("Tôi chỉ tập khoảng 3 tháng, nên chọn gói tập nào?", "GUEST");
        assertThat(reply.answer()).contains("không có gói đáp ứng", "Gói năm");
        assertThat(reply.actions()).extracting(AppGuideService.Action::routeKey).containsExactly("VIEW_PACKAGES");
    }
}
