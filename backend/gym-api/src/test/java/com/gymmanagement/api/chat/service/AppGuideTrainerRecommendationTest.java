package com.gymmanagement.api.chat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import com.gymmanagement.api.trainer.entity.Trainer;
import com.gymmanagement.api.trainer.repository.TrainerRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AppGuideTrainerRecommendationTest {
    @Test
    void limitsGuestToPackageQuestionsAndHasNoSuggestedQuestions() throws Exception {
        var guide = new AppGuideService(new ObjectMapper(), null, "unused",
                mock(MembershipPackageRepository.class), mock(TrainerRepository.class), true, false);
        guide.load();

        assertThat(guide.suggestions("GUEST")).hasSize(4);
        assertThat(guide.suggestions("MEMBER")).hasSize(4);
        assertThat(guide.suggestions("UNSUPPORTED")).isEmpty();
        var outside = guide.answer("Cách quét QR và đặt lịch PT?", "GUEST");
        assertThat(outside.responseType()).isEqualTo("LOGIN_REQUIRED");
        assertThat(outside.actions()).extracting(AppGuideService.Action::routeKey).containsExactly("LOGIN");
        assertThat(guide.answer("Gói tập của tôi còn bao lâu?", "GUEST").responseType())
                .isEqualTo("LOGIN_REQUIRED");
    }

    @Test
    void recommendsOnlyActiveTrainersWithMatchingSpecialties() throws Exception {
        var trainers = mock(TrainerRepository.class);
        var matching = mock(Trainer.class);
        var account = mock(AppUser.class);
        when(matching.getAccount()).thenReturn(account);
        when(account.isEnabled()).thenReturn(true);
        when(account.isLocked()).thenReturn(false);
        when(account.getDisplayName()).thenReturn("PT Minh");
        when(matching.getSpecialization()).thenReturn("Tăng cơ, giảm mỡ");
        when(matching.getExperienceYears()).thenReturn(4);
        var disabled = mock(Trainer.class);
        var disabledAccount = mock(AppUser.class);
        when(disabled.getAccount()).thenReturn(disabledAccount);
        when(disabledAccount.isEnabled()).thenReturn(false);
        when(trainers.findAll()).thenReturn(List.of(matching, disabled));

        var guide = new AppGuideService(new ObjectMapper(), null, "unused",
                mock(MembershipPackageRepository.class), trainers, true, false);
        guide.load();
        var answer = guide.answer("muốn tăng cơ giảm mỡ thì chọn huấn luyện viên nào", "MEMBER");
        assertThat(answer.answer()).contains("PT Minh", "Tăng cơ, giảm mỡ").doesNotContain("Không đủ thông tin");
        assertThat(answer.actions()).extracting(AppGuideService.Action::routeKey).containsExactly("TRAINERS");
    }
}
