package com.gymmanagement.api.chat.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymmanagement.api.chat.config.ChatbotProperties;
import com.gymmanagement.api.chat.config.GeminiProperties;
import com.gymmanagement.api.chat.dto.ChatResponse;
import com.gymmanagement.api.membership.dto.MembershipPackageResponse;
import com.gymmanagement.api.membership.entity.PackageStatus;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rule-based assistant for the first release. All package facts come directly
 * from the database so the assistant never invents a price or benefit.
 */
@Service
public class GymChatService {
    private static final Logger log = LoggerFactory.getLogger(GymChatService.class);
    private static final List<String> DEFAULT_QUESTIONS = List.of(
            "Các gói tập hiện có là gì?",
            "Gói nào có PT?",
            "Gói nào phù hợp người mới?",
            "Thông tin phòng gym");

    private final MembershipPackageRepository packageRepository;
    private final ChatbotProperties gym;
    private final GeminiProperties gemini;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public GymChatService(
            MembershipPackageRepository packageRepository,
            ChatbotProperties gym,
            GeminiProperties gemini,
            ObjectMapper objectMapper) {
        this.packageRepository = packageRepository;
        this.gym = gym;
        this.gemini = gemini;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(10)).build();
    }

    @Transactional(readOnly = true)
    public ChatResponse reply(String message) {
        var packages = packageRepository.findByStatusOrderByNameAsc(PackageStatus.ACTIVE)
                .stream()
                .map(MembershipPackageResponse::from)
                .toList();
        if (hasText(gemini.apiKey())) {
            var answer = askLlm(message, packages);
            if (answer != null) {
                return new ChatResponse(answer, DEFAULT_QUESTIONS, packages.stream().limit(3).toList());
            }
        }
        var query = normalize(message);

        if (containsAny(query, "dia chi", "o dau", "lien he", "so dien thoai", "gio mo cua", "gio dong cua")) {
            return new ChatResponse(gymInformation(), DEFAULT_QUESTIONS, List.of());
        }
        if (containsAny(query, "pt", "huan luyen vien", "personal trainer")) {
            var withPt = packages.stream().filter(item -> item.ptSessionsIncluded() > 0).toList();
            var answer = withPt.isEmpty()
                    ? "Hiện chưa có gói tập nào bao gồm buổi PT. Bạn có thể liên hệ lễ tân để được tư vấn thêm."
                    : "Các gói có kèm PT là: " + packageSummary(withPt)
                            + ". Bạn có thể chọn một gói bên dưới để xem chi tiết.";
            return new ChatResponse(answer, DEFAULT_QUESTIONS, withPt);
        }
        if (containsAny(query, "nguoi moi", "bat dau", "giam can", "tang co", "tu van", "phu hop")) {
            var recommendations = packages.stream()
                    .sorted(Comparator.comparing(MembershipPackageResponse::price))
                    .limit(3)
                    .toList();
            var answer = recommendations.isEmpty()
                    ? "Hiện chưa có gói tập đang mở bán."
                    : "Nếu bạn mới bắt đầu, hãy ưu tiên gói vừa ngân sách và có thời hạn phù hợp lịch tập của bạn. "
                            + "Bạn có thể tham khảo: " + packageSummary(recommendations)
                            + ". Bạn muốn tập trong bao lâu và ngân sách khoảng bao nhiêu?";
            return new ChatResponse(answer, DEFAULT_QUESTIONS, recommendations);
        }
        if (containsAny(query, "gia", "bao nhieu", "chi phi", "goi tap", "goi", "thoi han", "ngay")) {
            var answer = packages.isEmpty()
                    ? "Hiện chưa có gói tập đang mở bán."
                    : "Các gói đang mở bán: " + packageSummary(packages)
                            + ". Bạn có thể chọn gói bên dưới để xem mô tả và quyền lợi.";
            return new ChatResponse(answer, DEFAULT_QUESTIONS, packages);
        }
        if (containsAny(query, "xin chao", "chao", "hello", "hi")) {
            return new ChatResponse("Chào bạn! Mình là trợ lý " + gym.name()
                    + ". Mình có thể tư vấn gói tập, PT và thông tin phòng gym.", DEFAULT_QUESTIONS, List.of());
        }
        return new ChatResponse("Mình có thể hỗ trợ tư vấn gói tập, giá, thời hạn, số buổi PT và thông tin "
                + gym.name() + ". Bạn có thể thử hỏi: “Gói nào có PT?” hoặc “Các gói tập hiện có là gì?”.",
                DEFAULT_QUESTIONS, List.of());
    }

    private String gymInformation() {
        var details = new StringBuilder("Thông tin ").append(gym.name()).append(": ");
        if (hasText(gym.address())) details.append("địa chỉ ").append(gym.address()).append("; ");
        if (hasText(gym.openingHours())) details.append("giờ hoạt động ").append(gym.openingHours()).append("; ");
        if (hasText(gym.phone())) details.append("liên hệ ").append(gym.phone()).append(".");
        if (!hasText(gym.address()) && !hasText(gym.openingHours()) && !hasText(gym.phone())) {
            details.append("thông tin liên hệ chưa được cập nhật. Vui lòng liên hệ lễ tân.");
        }
        return details.toString().replace("; .", ".");
    }

    private String askLlm(String message, List<MembershipPackageResponse> packages) {
        try {
            var payload = objectMapper.createObjectNode();
            var systemInstruction = payload.putObject("system_instruction");
            systemInstruction.putArray("parts").addObject().put("text", llmInstructions(packages));
            var contents = payload.putArray("contents");
            var userContent = contents.addObject();
            userContent.put("role", "user");
            userContent.putArray("parts").addObject().put("text", message.trim());
            var generationConfig = payload.putObject("generationConfig");
            generationConfig.put("temperature", 0.3);
            generationConfig.put("maxOutputTokens", 500);

            var model = hasText(gemini.model()) ? gemini.model() : "gemini-2.0-flash";
            var baseUrl = hasText(gemini.baseUrl())
                    ? gemini.baseUrl()
                    : "https://generativelanguage.googleapis.com/v1beta";

            var request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/models/" + model + ":generateContent"))
                    .timeout(java.time.Duration.ofSeconds(30))
                    .header("x-goog-api-key", gemini.apiKey().trim())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
            var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Gemini request failed with HTTP status {}", response.statusCode());
                return null;
            }
            return extractText(objectMapper.readTree(response.body()));
        } catch (Exception exception) {
            log.warn("Gemini request failed; using the built-in package advisor", exception);
            return null;
        }
    }

    private String llmInstructions(List<MembershipPackageResponse> packages) {
        return """
                Bạn là trợ lý tư vấn của %s. Luôn trả lời bằng tiếng Việt, thân thiện và ngắn gọn.
                Chỉ sử dụng thông tin phòng gym và gói tập trong dữ liệu bên dưới. Không tự tạo giá,
                khuyến mãi, số buổi PT, giờ mở cửa hay chính sách không có trong dữ liệu. Nếu thiếu dữ liệu,
                hãy nói rõ khách cần liên hệ lễ tân. Không đưa chẩn đoán y khoa; với vấn đề sức khỏe, khuyên
                khách trao đổi chuyên gia. Hãy tư vấn dựa trên mục tiêu, thời gian và ngân sách của khách.

                Thông tin gym: %s
                Gói tập đang mở bán:
                %s
                """.formatted(gym.name(), gymInformation(), packageSummary(packages));
    }

    private String extractText(JsonNode response) {
        for (var candidate : response.path("candidates")) {
            for (var part : candidate.path("content").path("parts")) {
                if (!part.path("text").asText().isBlank()) {
                    return part.path("text").asText().trim();
                }
            }
        }
        return null;
    }

    private String packageSummary(List<MembershipPackageResponse> packages) {
        return packages.stream()
                .map(item -> "%s (%s, %d ngày%s)".formatted(
                        item.name(), formatPrice(item.price().doubleValue()), item.durationDays(),
                        item.ptSessionsIncluded() > 0 ? ", " + item.ptSessionsIncluded() + " buổi PT" : ""))
                .reduce((first, second) -> first + "; " + second)
                .orElse("");
    }

    private String formatPrice(double price) {
        return String.format(java.util.Locale.forLanguageTag("vi-VN"), "%,.0fđ", price);
    }

    private boolean containsAny(String value, String... keywords) {
        for (var keyword : keywords) if (value.contains(keyword)) return true;
        return false;
    }

    private String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(java.util.Locale.ROOT)
                .trim();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
