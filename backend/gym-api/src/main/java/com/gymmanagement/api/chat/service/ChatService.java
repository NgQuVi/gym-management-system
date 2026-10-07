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

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChatService {

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Value("${gemini.api.url:https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent}")
    private String geminiApiUrl;

    private final MemberRepository memberRepository;
    private final MemberSubscriptionRepository subscriptionRepository;
    private final MembershipPackageRepository packageRepository;
    private final FaqKnowledgeService faqKnowledgeService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    private static final String SYSTEM_KNOWLEDGE = """
            Bạn là trợ lý ảo AI thông minh của hệ thống Gym Management System (ứng dụng di động dành cho Hội viên).
            Nhiệm vụ của bạn là hỗ trợ hội viên giải đáp các thắc mắc về phòng gym, gói tập, lịch sử sử dụng, và HƯỚNG DẪN SỬ DỤNG APP.
            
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
                       FaqKnowledgeService faqKnowledgeService,
                       ObjectMapper objectMapper) {
        this.memberRepository = memberRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.packageRepository = packageRepository;
        this.faqKnowledgeService = faqKnowledgeService;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newHttpClient();
    }

    @Transactional(readOnly = true)
    public ChatResponse getAiResponse(UUID accountId, String userMessage, List<com.gymmanagement.api.chat.dto.ChatRequest.HistoryItem> history) {
        Member member = memberRepository.findByAccountId(accountId).orElse(null);
        var activePackages = packageRepository.findByStatusOrderByNameAsc(PackageStatus.ACTIVE);
        var subscriptionOpt = member == null
                ? java.util.Optional.<MemberSubscription>empty()
                : subscriptionRepository.findFirstByMemberIdAndStatusOrderByEndDateDesc(member.getId(), SubscriptionStatus.ACTIVE);

        var deterministicReply = deterministicReply(userMessage, activePackages, subscriptionOpt.orElse(null));
        if (deterministicReply != null) return new ChatResponse(deterministicReply, null, null);

        var faqAnswer = faqKnowledgeService.findAnswer(userMessage);
        if (faqAnswer.isPresent()) return new ChatResponse(faqAnswer.get(), null, null);

        if (geminiApiKey == null || geminiApiKey.isBlank() || "YOUR_GEMINI_API_KEY".equals(geminiApiKey)) {
            return new ChatResponse("Mình có thể hỗ trợ về gói tập, PT, bảo lưu và QR. "
                    + "Với câu hỏi cần tư vấn mở, trợ lý AI hiện chưa được cấu hình.", null, null);
        }

        StringBuilder contextBuilder = new StringBuilder(SYSTEM_KNOWLEDGE)
                .append("\n\n")
                .append(ChatbotScenario.RULES);

        contextBuilder.append("\n--- DANH SÁCH CÁC GÓI TẬP ĐANG BÁN ---\n");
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
            
            Map<String, Object> part = new HashMap<>();
            part.put("text", userMessage);
            Map<String, Object> content = new HashMap<>();
            content.put("role", "user");
            content.put("parts", List.of(part));
            contents.add(content);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("contents", contents);
            requestBody.put("system_instruction", Map.of(
                    "parts", List.of(Map.of("text", systemInstruction))));

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(geminiApiUrl + "?key=" + geminiApiKey))
                    .header("Content-Type", "application/json")
                    .timeout(java.time.Duration.ofSeconds(60))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                JsonNode rootNode = objectMapper.readTree(response.body());
                String rawText = rootNode.path("candidates").get(0)
                        .path("content").path("parts").get(0)
                        .path("text").asText();
                
                return new ChatResponse(rawText, null, null);
            } else if (response.statusCode() == 503) {
                System.err.println("Gemini API Overloaded (503): " + response.body());
                return new ChatResponse("Trợ lý AI đang bận. Bạn vui lòng thử lại sau ít phút hoặc liên hệ lễ tân để được hỗ trợ.", null, null);
            } else {
                System.err.println("Gemini API Error: " + response.body());
                return new ChatResponse("Mình chưa thể xử lý câu hỏi này lúc này. Bạn vui lòng thử lại hoặc liên hệ lễ tân để được hỗ trợ.", null, null);
            }
        } catch (Exception e) {
            e.printStackTrace();
            return new ChatResponse("Mình chưa thể kết nối trợ lý AI. Bạn vui lòng thử lại hoặc liên hệ lễ tân để được hỗ trợ.", null, null);
        }
    }

    private String deterministicReply(
            String message,
            List<com.gymmanagement.api.membership.entity.MembershipPackage> packages,
            MemberSubscription subscription) {
        String query = normalize(message);
        if (hasAny(query, "xin chao", "chao", "hello", "ban giup duoc gi", "tu van")) {
            return "Chào bạn! Mình có thể hỗ trợ về gói tập, đặt lịch PT, bảo lưu, QR ra vào và lịch sử tập trên PulseFit. Bạn đang cần hỗ trợ mục nào?";
        }
        if (hasAny(query, "huy goi", "huy the", "khong dung goi nua")) {
            return "Bạn mở Tài khoản > Hủy gói tập, đọc thông báo và xác nhận nếu muốn tiếp tục. Nếu chỉ tạm nghỉ, bạn có thể dùng tính năng Bảo lưu. Chính sách hoàn tiền cần lễ tân xác nhận.";
        }
        if (hasAny(query, "bao luu", "tam nghi", "di cong tac")) {
            return "Bạn vào Tài khoản > Bảo lưu gói tập hoặc Trang chủ > Bảo lưu, chọn ngày và lý do rồi gửi yêu cầu. Mỗi yêu cầu tối đa 3 tháng; đơn cần quản trị viên duyệt và chưa làm gói dừng ngay.";
        }
        if (hasAny(query, "qr", "check in", "check-in", "check out", "check-out")) {
            return "Bạn mở Trang chủ > Check-in / Out để lấy QR. Mã có hiệu lực 30 giây, dùng một lần; tạo mã mới sẽ vô hiệu mã cũ. QR không trừ lượt PT.";
        }
        if (hasAny(query, "huy lich", "huy buoi", "doi lich", "doi pt")) {
            return "Bạn có thể hủy lịch đang chờ hoặc đã xác nhận trước giờ bắt đầu ít nhất 60 phút tại Lịch hẹn. Hủy hợp lệ không trừ lượt PT. Hệ thống chưa đổi lịch trực tiếp; hãy hủy lịch cũ nếu đủ điều kiện rồi đặt lịch mới.";
        }
        if (hasAny(query, "dat pt", "dat lich", "book pt")) {
            return "Bạn vào PT, chọn huấn luyện viên và khung giờ khả dụng rồi gửi yêu cầu. Lịch sẽ chờ PT xác nhận. Bạn cần gói còn hiệu lực, còn lượt PT và không trùng lịch.";
        }
        if (hasAny(query, "goi cua toi", "goi dang dung", "het han khi nao", "han su dung")) {
            if (subscription == null) return "Hiện hệ thống chưa tìm thấy gói đang hoạt động của bạn. Bạn có thể xem Gói tập tại Tài khoản hoặc chọn mua gói mới.";
            return "Bạn đang dùng gói %s, từ %s đến %s. Bạn cũng có thể xem chi tiết tại Tài khoản > Gói tập hiện tại."
                    .formatted(subscription.getMembershipPackage().getName(), subscription.getStartDate(), subscription.getEndDate());
        }
        BigDecimal budget = extractBudget(query);
        if (budget != null) {
            var matches = packages.stream().filter(item -> item.getPrice().compareTo(budget) <= 0).toList();
            if (matches.isEmpty()) return "Với ngân sách %s, hiện chưa có gói đang mở bán phù hợp. Gói thấp nhất là %s."
                    .formatted(formatPrice(budget), packageSummary(packages.stream().min(Comparator.comparing(item -> item.getPrice())).stream().toList()));
            return "Với ngân sách %s, bạn có thể cân nhắc: %s. Bạn ưu tiên thời hạn hay số buổi PT?"
                    .formatted(formatPrice(budget), packageSummary(matches));
        }
        if (hasAny(query, "goi nao", "danh sach goi", "bang gia", "gia goi", "goi tap")) {
            return packages.isEmpty() ? "Hiện chưa có gói tập nào đang mở bán." : "Các gói đang mở bán: " + packageSummary(packages) + ". Bạn muốn so sánh gói nào?";
        }
        if (hasAny(query, "dia chi", "hotline", "gio mo cua", "dong cua", "ngay le")) {
            return "Mình chưa có thông tin liên hệ hoặc giờ hoạt động chính thức đã được xác nhận. Bạn hãy hỏi lễ tân trước khi đến.";
        }
        return null;
    }

    private BigDecimal extractBudget(String query) {
        var matcher = java.util.regex.Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(tr|trieu|m)\\b").matcher(query);
        if (!matcher.find()) return null;
        return new BigDecimal(matcher.group(1).replace(',', '.')).multiply(BigDecimal.valueOf(1_000_000));
    }

    private String packageSummary(List<com.gymmanagement.api.membership.entity.MembershipPackage> packages) {
        return packages.stream().map(item -> "%s (%s, %d ngày, %d buổi PT)".formatted(
                item.getName(), formatPrice(item.getPrice()), item.getDurationDays(), item.getPtSessionsIncluded()))
                .reduce((left, right) -> left + "; " + right).orElse("chưa có gói");
    }

    private String formatPrice(BigDecimal amount) {
        return String.format(java.util.Locale.forLanguageTag("vi-VN"), "%,.0fđ", amount);
    }

    private boolean hasAny(String value, String... keywords) {
        for (String keyword : keywords) if (value.contains(keyword)) return true;
        return false;
    }

    private String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(java.util.Locale.ROOT).trim();
    }
}
