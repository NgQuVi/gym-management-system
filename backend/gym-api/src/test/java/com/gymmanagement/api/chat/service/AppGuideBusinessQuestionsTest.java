package com.gymmanagement.api.chat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import com.gymmanagement.api.trainer.repository.TrainerRepository;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class AppGuideBusinessQuestionsTest {
    private record Case(String role, String question, String route, String answerPart, String responseType) {}

    static Stream<Case> businessQuestions() {
        return Stream.of(
                new Case("GUEST", "Các gói tập của phòng gym này là gì?", "VIEW_PACKAGES", "gói tập", "GROUNDED_ANSWER"),
                new Case("GUEST", "Có 2 triệu nên chọn gói tập nào?", "VIEW_PACKAGES", "gói tập", "GROUNDED_ANSWER"),
                new Case("GUEST", "Gói tập của tôi còn bao lâu?", "LOGIN", "đăng nhập", "LOGIN_REQUIRED"),
                new Case("GUEST", "Tôi còn bao nhiêu buổi PT?", "LOGIN", "đăng nhập", "LOGIN_REQUIRED"),
                new Case("GUEST", "Cách đặt lịch PT?", "LOGIN", "đăng nhập", "LOGIN_REQUIRED"),
                new Case("GUEST", "Làm sao đăng ký tài khoản?", "LOGIN", "lễ tân", "FAQ_FALLBACK"),
                new Case("GUEST", "Ứng dụng có chức năng gì?", "", "Lịch hẹn", "GROUNDED_ANSWER"),
                new Case("MEMBER", "App có chức năng gì vậy?", "", "Lịch hẹn", "GROUNDED_ANSWER"),
                new Case("MEMBER", "Xem gói tập của tôi ở đâu?", "MY_PACKAGE", "Tài khoản", "FAQ_FALLBACK"),
                new Case("MEMBER", "Số buổi PT còn lại xem ở đâu?", "MY_PACKAGE", "lượt PT", "FAQ_FALLBACK"),
                new Case("MEMBER", "Làm sao đặt lịch PT?", "TRAINERS", "PT", "FAQ_FALLBACK"),
                new Case("MEMBER", "Lịch PT vừa đặt đã được xác nhận chưa?", "MY_BOOKINGS", "Lịch hẹn", "FAQ_FALLBACK"),
                new Case("MEMBER", "Tôi hủy lịch PT trước bao lâu?", "MY_BOOKINGS", "60 phút", "FAQ_FALLBACK"),
                new Case("MEMBER", "Mã QR hết hạn thì làm sao?", "MY_QR", "30 giây", "FAQ_FALLBACK"),
                new Case("MEMBER", "Khi ra về có cần quét QR không?", "MY_QR", "check-out", "FAQ_FALLBACK"),
                new Case("MEMBER", "Gửi yêu cầu bảo lưu có hiệu lực ngay không?", "HOLD_REQUEST", "duyệt", "FAQ_FALLBACK"),
                new Case("MEMBER", "Đánh giá PT ở đâu?", "MY_BOOKINGS", "hoàn thành", "FAQ_FALLBACK"),
                new Case("MEMBER", "Xem lịch sử tập ở đâu?", "WORKOUT_HISTORY", "Lịch sử tập", "FAQ_FALLBACK"),
                new Case("MEMBER", "Tôi xem chỉ số cơ thể ở đâu?", "BODY_HISTORY", "Lịch sử Body", "FAQ_FALLBACK"),
                new Case("MEMBER", "Tôi muốn đổi mật khẩu", "PROFILE", "Tài khoản", "FAQ_FALLBACK"),
                new Case("MEMBER", "Tôi xem hồ sơ ở đâu?", "PROFILE", "Tài khoản", "FAQ_FALLBACK"),
                new Case("MEMBER", "Xem thông báo ở đâu?", "NOTIFICATIONS", "Thông báo", "FAQ_FALLBACK"),
                new Case("MEMBER", "Gia hạn gói và thanh toán thế nào?", "VIEW_PACKAGES", "lễ tân", "FAQ_FALLBACK")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("businessQuestions")
    void answersVerifiedBusinessQuestions(Case scenario) throws Exception {
        var guide = new AppGuideService(new ObjectMapper(), null, "unused",
                mock(MembershipPackageRepository.class), mock(TrainerRepository.class), true, false);
        guide.load();
        var reply = guide.answer(scenario.question(), scenario.role());
        assertThat(reply.responseType()).isEqualTo(scenario.responseType());
        assertThat(reply.answer()).containsIgnoringCase(scenario.answerPart())
                .doesNotContain("**", "```", "###");
        assertThat(reply.actions()).extracting(AppGuideService.Action::routeKey)
                .containsExactly(scenario.route().isEmpty() ? new String[]{} : new String[]{scenario.route()});
    }
}
