package com.gymmanagement.api.chat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import com.gymmanagement.api.trainer.repository.TrainerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class AppGuideAiSmokeTest {
    @Test
    void handlesRealModelResponsesWithoutMarkdownOrWrongActions() throws Exception {
        Path env = Path.of("../../.env");
        Assumptions.assumeTrue(Files.exists(env), "Local Gemini key unavailable");
        String key = Files.readAllLines(env).stream().filter(line -> line.startsWith("GEMINI_API_KEY="))
                .map(line -> line.substring("GEMINI_API_KEY=".length())).findFirst().orElse("");
        Assumptions.assumeTrue(!key.isBlank(), "Local Gemini key unavailable");
        try (Client client = Client.builder().apiKey(key)
                .httpOptions(HttpOptions.builder().timeout(12000)
                        .retryOptions(HttpRetryOptions.builder().attempts(1).build()).build()).build()) {
            var guide = new AppGuideService(new ObjectMapper(), client,
                    System.getProperty("chatbot.test.model", "gemini-3.5-flash-lite"),
                    mock(MembershipPackageRepository.class), mock(TrainerRepository.class), true, true);
            guide.load();
            var aiCount = new AtomicInteger();
            assertQuestion(guide, "Tôi xem thông tin buổi tập ở đâu?", "WORKOUT_HISTORY", aiCount);
            assertQuestion(guide, "Cách đặt lịch PT?", "TRAINERS", aiCount);
            assertQuestion(guide, "Đánh giá PT ở đâu?", "MY_BOOKINGS", aiCount);
            assertQuestion(guide, "Mã QR vào cổng hết hạn thì phải làm sao?", "MY_QR", aiCount);
            assertQuestion(guide, "Gửi yêu cầu bảo lưu có dừng gói ngay không?", "HOLD_REQUEST", aiCount);
            assertQuestion(guide, "Tôi hủy lịch PT trước bao lâu?", "MY_BOOKINGS", aiCount);
            assertQuestion(guide, "Tôi xem thông báo về lịch ở đâu?", "NOTIFICATIONS", aiCount);
            assertQuestion(guide, "Yêu cầu đặt lịch PT gửi đi đã được duyệt chưa?", "MY_BOOKINGS", aiCount);
            assertQuestion(guide, "Tôi có được đánh giá PT trước khi hoàn thành buổi tập không?", "MY_BOOKINGS", aiCount);
            assertQuestion(guide, "Quét mã QR lúc ra về có cần thiết không?", "MY_QR", aiCount);
            assertQuestion(guide, "Tôi muốn xem số buổi PT còn lại của gói đang dùng", "MY_PACKAGE", aiCount);
            assertQuestion(guide, "Sau khi gửi bảo lưu thì gói tập đã dừng chưa?", "HOLD_REQUEST", aiCount);
            assertQuestion(guide, "Tôi muốn xem lịch sử các buổi tập với PT", "WORKOUT_HISTORY", aiCount);
            assertQuestion(guide, "Chọn huấn luyện viên và xem lịch trống ở đâu?", "TRAINERS", aiCount);
            assertQuestion(guide, "Tôi xem chỉ số cơ thể đã được PT cập nhật ở đâu?", "BODY_HISTORY", aiCount);
            assertQuestion(guide, "Thanh toán gói tập bằng cách nào?", "VIEW_PACKAGES", aiCount);
            assertQuestion(guide, "Lịch hẹn PT bị từ chối thì xem trạng thái ở đâu?", "MY_BOOKINGS", aiCount);
            assertThat(aiCount.get()).isGreaterThan(0);
        }
    }

    private void assertQuestion(AppGuideService guide, String question, String route, AtomicInteger aiCount) {
        var reply = guide.answer(question, "MEMBER");
        System.out.println(question + " => " + reply.responseType() + " | " + reply.answer());
        assertThat(reply.responseType()).isIn("AI_GROUNDED", "FAQ_FALLBACK");
        if (reply.responseType().equals("AI_GROUNDED")) aiCount.incrementAndGet();
        assertThat(reply.answer()).isNotBlank().doesNotContain("**", "```", "###");
        if (route.equals("BODY_HISTORY")) assertThat(reply.answer()).contains("Lịch sử Body");
        if (question.contains("số buổi PT còn lại"))
            assertThat(reply.answer()).doesNotContain("lượt PT chỉ tăng", "lượt còn lại tăng");
        assertThat(reply.actions()).extracting(AppGuideService.Action::routeKey).containsExactly(route);
    }
}
