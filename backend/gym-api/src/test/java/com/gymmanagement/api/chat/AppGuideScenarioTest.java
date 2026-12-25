package com.gymmanagement.api.chat;

import com.gymmanagement.api.chat.service.AppGuideService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:app_guide_scenario_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "auth.demo-seed.enabled=false",
        "auth.bootstrap-admin.enabled=false",
        "chatbot.ai.enabled=false"
})
class AppGuideScenarioTest {
    @Autowired AppGuideService guide;

    private record Scenario(String role, String question, String route) {}

    @Test
    void answersRealGymQuestionsWithRelevantActionsAndReadableText() {
        var scenarios = List.of(
                new Scenario("GUEST", "Làm sao đăng ký tài khoản hội viên?", "LOGIN"),
                new Scenario("GUEST", "Gói tập nào đang bán?", "VIEW_PACKAGES"),
                new Scenario("GUEST", "Có 5 triệu thì nên chọn gói nào?", "VIEW_PACKAGES"),
                new Scenario("MEMBER", "Tôi xem thông tin buổi tập ở đâu?", "WORKOUT_HISTORY"),
                new Scenario("MEMBER", "Cách đặt lịch PT?", "TRAINERS"),
                new Scenario("MEMBER", "Xem trạng thái lịch hẹn PT ở đâu?", "MY_BOOKINGS"),
                new Scenario("MEMBER", "Tôi hủy lịch PT trước bao lâu?", "MY_BOOKINGS"),
                new Scenario("MEMBER", "Khi ra về có cần quét QR không?", "MY_QR"),
                new Scenario("MEMBER", "Gửi yêu cầu bảo lưu có hiệu lực ngay không?", "HOLD_REQUEST"),
                new Scenario("MEMBER", "Xem thông báo ở đâu?", "NOTIFICATIONS"),
                new Scenario("MEMBER", "Đánh giá PT ở đâu?", "MY_BOOKINGS"));
        var trainerQuestion = guide.answer("muốn tăng cơ giảm mỡ thì chọn huấn luyện viên nào", "MEMBER");
        System.out.println("TRAINER RECOMMENDATION => " + trainerQuestion.answer());
        assertThat(trainerQuestion.answer()).isNotBlank().doesNotContain("Không đủ thông tin");
        assertThat(trainerQuestion.actions()).extracting(AppGuideService.Action::routeKey).containsExactly("TRAINERS");
        for (var scenario : scenarios) {
            var reply = guide.answer(scenario.question(), scenario.role());
            System.out.println(scenario.role() + " | " + scenario.question() + " => " + reply.responseType()
                    + " | " + reply.answer() + " | " + reply.actions());
            assertThat(reply.answer()).isNotBlank().doesNotContain("**", "```", "###");
            assertThat(reply.actions()).extracting(AppGuideService.Action::routeKey)
                    .contains(scenario.route());
            if (scenario.question().contains("đăng ký tài khoản"))
                assertThat(reply.responseType()).isEqualTo("FAQ_FALLBACK");
            if (scenario.question().contains("Đánh giá")) assertThat(reply.answer()).contains("đánh giá");
            if (scenario.question().contains("buổi tập ở đâu")) assertThat(reply.answer()).contains("Lịch sử tập");
            if (scenario.question().contains("Cách đặt lịch")) assertThat(reply.answer()).contains("chọn PT");
        }
    }
}
