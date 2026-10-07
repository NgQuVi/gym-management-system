package com.gymmanagement.api.chat.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import com.gymmanagement.api.membership.entity.PackageStatus;
import com.gymmanagement.api.chat.dto.ChatResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChatService {

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Value("${gemini.api.url:https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent}")
    private String geminiApiUrl;

    private final MemberRepository memberRepository;
    private final MemberSubscriptionRepository subscriptionRepository;
    private final MembershipPackageRepository packageRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    private static final String SYSTEM_KNOWLEDGE = """
            Bạn là trợ lý ảo AI thông minh của hệ thống Gym Management System (ứng dụng di động dành cho Hội viên).
            Nhiệm vụ của bạn là hỗ trợ hội viên giải đáp các thắc mắc về phòng gym, gói tập, lịch sử dụng, và HƯỚNG DẪN SỬ DỤNG APP.
            Giờ mở cửa: 5:00 sáng - 22:00 đêm mỗi ngày. Quy định: Mang theo khăn tập cá nhân, đi giày thể thao.
            
            --- HƯỚNG DẪN SỬ DỤNG ỨNG DỤNG CHO HỘI VIÊN ---
            1. Check-in / Check-out: Hội viên nhấn nút "Check-in / Out" màu xanh ở dưới cùng màn hình Trang chủ để quét mã QR tại quầy lễ tân.
            2. Xem thông tin gói tập & Bảo lưu: Vào tab "Tài khoản" -> Chọn "Gói tập của tôi" để xem hoặc yêu cầu bảo lưu (Hold) thẻ.
            3. Mua gói tập mới: Vào mục "Tiện ích" trên Trang chủ -> "Gói tập", hoặc tab "Tài khoản" -> "Mua gói tập".
            4. Đặt lịch PT: Nhấn vào tab "PT" ở thanh menu dưới cùng -> Chọn PT muốn tập -> Nhấn "Đặt lịch". Hoặc vào "Tiện ích" -> "Chọn PT".
            5. Xem lịch sử tập luyện / Đo lường: Vào "Tiện ích" -> Chọn "Lịch sử tập" hoặc "Đo lường" (chỉ số cơ thể, cân nặng).
            6. Xem lịch hẹn: Vào tab "Lịch hẹn" để xem các buổi tập PT đã đặt.
            
            Hãy trả lời bằng tiếng Việt, ngắn gọn, súc tích, lịch sự và thân thiện. Không được bịa đặt tính năng không có trong hướng dẫn.
            """;

    public ChatService(MemberRepository memberRepository,
                       MemberSubscriptionRepository subscriptionRepository,
                       MembershipPackageRepository packageRepository,
                       ObjectMapper objectMapper) {
        this.memberRepository = memberRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.packageRepository = packageRepository;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newHttpClient();
    }

    @Transactional(readOnly = true)
    public ChatResponse getAiResponse(UUID accountId, String userMessage, List<com.gymmanagement.api.chat.dto.ChatRequest.HistoryItem> history) {
        if (geminiApiKey == null || geminiApiKey.isEmpty() || "YOUR_GEMINI_API_KEY".equals(geminiApiKey)) {
            return new ChatResponse("Tính năng Chat AI đang bảo trì do chưa cấu hình API Key. Vui lòng thêm gemini.api.key vào file cấu hình hệ thống.", null, null);
        }

        Member member = memberRepository.findByAccountId(accountId).orElse(null);
        StringBuilder contextBuilder = new StringBuilder(SYSTEM_KNOWLEDGE);
        
        contextBuilder.append("\n\nBẠN PHẢI LUÔN LUÔN TRẢ VỀ ĐỊNH DẠNG JSON (KHÔNG bọc trong ```json). Định dạng:\n");
        contextBuilder.append("{\"reply\": \"Câu trả lời của bạn gửi cho khách\", \"action\": \"TÊN_HÀNH_ĐỘNG\", \"targetId\": \"ID_MỤC_TIÊU\"}\n");
        contextBuilder.append("- action có thể là: NAVIGATE_TO_PT, NAVIGATE_TO_MEMBERSHIP, NAVIGATE_TO_BOOKING, NAVIGATE_TO_HISTORY. Nếu không cần điều hướng, để action là null.\n\n");

        contextBuilder.append("\n--- DANH SÁCH CÁC GÓI TẬP ĐANG BÁN ---\n");
        var activePackages = packageRepository.findByStatusOrderByNameAsc(PackageStatus.ACTIVE);
        if (activePackages.isEmpty()) {
            contextBuilder.append("- Hiện tại chưa có gói tập nào đang mở bán.\n");
        } else {
            for (var pkg : activePackages) {
                contextBuilder.append("- ").append(pkg.getName())
                              .append(" (").append(pkg.getDurationDays()).append(" ngày)")
                              .append(": Giá ").append(pkg.getPrice()).append(" VNĐ. ")
                              .append("Mô tả: ").append(pkg.getDescription()).append("\n");
            }
        }

        if (member != null) {
            contextBuilder.append("\n--- THÔNG TIN HỘI VIÊN ĐANG CHAT ---\n");
            contextBuilder.append("- Tên hội viên: ").append(member.getFullName()).append("\n");
            var subscriptionOpt = subscriptionRepository.findFirstByMemberIdAndStatusOrderByEndDateDesc(member.getId(), SubscriptionStatus.ACTIVE);
            if (subscriptionOpt.isPresent()) {
                MemberSubscription sub = subscriptionOpt.get();
                contextBuilder.append("- Gói tập đang sử dụng: ").append(sub.getMembershipPackage().getName()).append("\n");
                contextBuilder.append("- Ngày bắt đầu: ").append(sub.getStartDate()).append("\n");
                contextBuilder.append("- Ngày hết hạn: ").append(sub.getEndDate()).append("\n");
            } else {
                contextBuilder.append("- Trạng thái gói tập: Chưa có gói tập nào đang kích hoạt.\n");
            }
        }

        return callGeminiApi(contextBuilder.toString(), userMessage, history);
    }

    private ChatResponse callGeminiApi(String systemInstruction, String userMessage, List<com.gymmanagement.api.chat.dto.ChatRequest.HistoryItem> history) {
        try {
            java.util.ArrayList<Map<String, Object>> contents = new java.util.ArrayList<>();
            
            // Convert history to Gemini API format
            if (history != null) {
                for (var item : history) {
                    Map<String, Object> historyPart = new HashMap<>();
                    historyPart.put("text", item.text());
                    Map<String, Object> historyContent = new HashMap<>();
                    historyContent.put("role", "user".equals(item.role()) ? "user" : "model");
                    historyContent.put("parts", List.of(historyPart));
                    contents.add(historyContent);
                }
            }
            
            // Add current message with system instructions hidden inside
            String fullPrompt = systemInstruction + "\n--- CÂU HỎI TỪ KHÁCH HÀNG ---\n" + userMessage;
            Map<String, Object> part = new HashMap<>();
            part.put("text", fullPrompt);
            Map<String, Object> content = new HashMap<>();
            content.put("role", "user");
            content.put("parts", List.of(part));
            contents.add(content);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("contents", contents);

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(geminiApiUrl + "?key=" + geminiApiKey))
                    .header("Content-Type", "application/json")
                    .timeout(java.time.Duration.ofSeconds(25))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                JsonNode rootNode = objectMapper.readTree(response.body());
                String rawText = rootNode.path("candidates").get(0)
                        .path("content").path("parts").get(0)
                        .path("text").asText();
                
                // Parse JSON response
                try {
                    // Remove markdown code blocks if AI still output them
                    String cleanJson = rawText.replaceAll("(?s)^```json\\\\s*", "").replaceAll("(?s)\\\\s*```$", "").trim();
                    JsonNode replyNode = objectMapper.readTree(cleanJson);
                    String reply = replyNode.has("reply") ? replyNode.get("reply").asText() : rawText;
                    String action = replyNode.hasNonNull("action") ? replyNode.get("action").asText() : null;
                    String targetId = replyNode.hasNonNull("targetId") ? replyNode.get("targetId").asText() : null;
                    return new ChatResponse(reply, action, targetId);
                } catch (Exception parseEx) {
                    // Fallback if not valid JSON
                    return new ChatResponse(rawText, null, null);
                }
            } else if (response.statusCode() == 503) {
                System.err.println("Gemini API Overloaded (503): " + response.body());
                return new ChatResponse("Dạ hiện tại hệ thống AI đang có quá nhiều lượt truy cập. Anh/chị vui lòng thử lại sau ít phút nhé!", null, null);
            } else {
                System.err.println("Gemini API Error: " + response.body());
                return new ChatResponse("Xin lỗi, hiện tại tôi không thể trả lời. (Lỗi từ server AI)", null, null);
            }
        } catch (Exception e) {
            e.printStackTrace();
            return new ChatResponse("Xin lỗi, đã xảy ra sự cố kết nối với hệ thống AI.", null, null);
        }
    }
}
