package com.gymmanagement.api.chat.service;

import com.google.genai.Client;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.MembershipPackage;
import com.gymmanagement.api.membership.entity.PackageStatus;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import com.gymmanagement.api.chat.dto.ChatResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChatService {

    private final Client genAiClient;
    private final String modelName;
    private final MemberRepository memberRepository;
    private final MemberSubscriptionRepository subscriptionRepository;
    private final MembershipPackageRepository packageRepository;
    private final FaqKnowledgeService faqKnowledgeService;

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

    public ChatService(@org.springframework.lang.Nullable Client genAiClient,
                       @Qualifier("geminiModelName") String modelName,
                       MemberRepository memberRepository,
                       MemberSubscriptionRepository subscriptionRepository,
                       MembershipPackageRepository packageRepository,
                       FaqKnowledgeService faqKnowledgeService) {
        this.genAiClient = genAiClient;
        this.modelName = modelName;
        this.memberRepository = memberRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.packageRepository = packageRepository;
        this.faqKnowledgeService = faqKnowledgeService;
    }

    @Transactional(readOnly = true)
    public ChatResponse getAiResponse(UUID accountId, String userMessage, List<com.gymmanagement.api.chat.dto.ChatRequest.HistoryItem> history) {
        Member member = memberRepository.findByAccountId(accountId).orElse(null);
        var activePackages = packageRepository.findByStatusOrderByNameAsc(PackageStatus.ACTIVE);
        var subscriptionOpt = member == null
                ? java.util.Optional.<MemberSubscription>empty()
                : subscriptionRepository.findFirstByMemberIdAndStatusOrderByEndDateDesc(member.getId(), SubscriptionStatus.ACTIVE);

        // Tầng 1: Deterministic — chỉ giữ lại các thao tác nhanh về app, không chặn câu hỏi tư vấn
        var deterministicReply = deterministicReply(userMessage, subscriptionOpt.orElse(null));
        if (deterministicReply != null) return new ChatResponse(deterministicReply, null, null);

        // Tầng 2 (Thay thế FAQ cũ): Toàn bộ tri thức nghiệp vụ đã được chuyển vào prompts/Context.md
        // để Gemini AI phân tích câu hỏi và trả lời thông minh, tự nhiên theo đúng ngữ cảnh thực tế.

        // Tầng 3: Google Gen AI SDK — tư vấn thông minh dựa trên dữ liệu DB và Context.md
        // Xây dựng System Instruction kết hợp quy tắc + dữ liệu gói tập từ DB + thông tin hội viên
        StringBuilder contextBuilder = new StringBuilder(SYSTEM_KNOWLEDGE)
                .append("\n\n")
                .append(ChatbotScenario.RULES);

        // Phase 2 - Step 2.2: Context Builder — nạp dữ liệu gói tập từ DB
        contextBuilder.append("\n--- DANH SÁCH CÁC GÓI TẬP ĐANG BÁN (DỮ LIỆU THỰC TẾ TỪ DATABASE) ---\n");
        if (activePackages.isEmpty()) {
            contextBuilder.append("- Hiện tại chưa có gói tập nào đang mở bán.\n");
        } else {
            for (var pkg : activePackages) {
                contextBuilder.append("- **").append(pkg.getName()).append("** (Mã: ").append(pkg.getPackageCode()).append(")\n")
                              .append("  + Giá: ").append(formatPrice(pkg.getPrice())).append("\n")
                              .append("  + Thời hạn: ").append(pkg.getDurationDays()).append(" ngày\n")
                              .append("  + Số buổi PT đi kèm: ").append(pkg.getPtSessionsIncluded()).append(" buổi\n")
                              .append("  + Chi tiết quyền lợi: ").append(pkg.getDescription()).append("\n\n");
            }
        }

        // Phase 2 - Step 2.3: Thông tin hội viên hiện tại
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

        return callGeminiSdk(contextBuilder.toString(), userMessage, history, activePackages);
    }

    /**
     * Gọi Google Gemini API thông qua SDK chính thức com.google.genai.
     * System Instruction được tách riêng hoàn toàn khỏi contents người dùng
     * để ngăn chặn Prompt Injection.
     */
    private ChatResponse callGeminiSdk(String systemInstructionText, String userMessage,
                                       List<com.gymmanagement.api.chat.dto.ChatRequest.HistoryItem> history,
                                       List<MembershipPackage> activePackages) {
        // Kiểm tra Client có khả dụng không (API Key có được cấu hình không)
        if (genAiClient == null) {
            return buildFallbackPackageAdvice(activePackages, userMessage);
        }

        try {
            // 1. Tạo System Instruction sử dụng Content + Part (chuẩn SDK)
            Content systemInstruction = Content.builder()
                    .parts(List.of(Part.fromText(systemInstructionText)))
                    .build();

            GenerateContentConfig config = GenerateContentConfig.builder()
                    .systemInstruction(systemInstruction)
                    .temperature(0.5f)
                    .maxOutputTokens(350)
                    .build();

            // 2. Xây dựng danh sách Contents (lịch sử chat + tin nhắn hiện tại)
            List<Content> contents = new ArrayList<>();
            if (history != null) {
                for (var item : history) {
                    contents.add(Content.builder()
                            .role("user".equals(item.role()) ? "user" : "model")
                            .parts(List.of(Part.fromText(item.text())))
                            .build());
                }
            }
            contents.add(Content.builder()
                    .role("user")
                    .parts(List.of(Part.fromText(userMessage)))
                    .build());

            // 3. Gọi model thông qua SDK
            GenerateContentResponse response = genAiClient.models.generateContent(
                    modelName,
                    contents,
                    config
            );

            String replyText = response.text();
            if (replyText == null || replyText.isBlank()) {
                return buildFallbackPackageAdvice(activePackages, userMessage);
            }

            return new ChatResponse(replyText, null, null);

        } catch (Exception e) {
            System.err.println("Google Gen AI SDK Error: " + e.getMessage());
            e.printStackTrace();
            return buildFallbackPackageAdvice(activePackages, userMessage);
        }
    }

    /**
     * Phase 5 - Cơ chế Fallback: Khi AI không khả dụng, tự động render
     * bảng giá gói tập từ Database để trả lời hội viên.
     */
    private ChatResponse buildFallbackPackageAdvice(List<MembershipPackage> packages, String userMessage) {
        if (packages == null || packages.isEmpty()) {
            return new ChatResponse("Mình có thể hỗ trợ về gói tập, PT, bảo lưu và QR. "
                    + "Hệ thống tư vấn AI hiện chưa được cấu hình. Bạn vui lòng liên hệ lễ tân để được hỗ trợ.", null, null);
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Hệ thống tư vấn AI đang bận. Dưới đây là **bảng giá và chi tiết các gói tập** hiện có tại phòng gym để bạn tham khảo:\n\n");

        for (var pkg : packages) {
            sb.append("**").append(pkg.getName()).append("**\n")
              .append("- Giá: ").append(formatPrice(pkg.getPrice())).append("\n")
              .append("- Thời hạn: ").append(pkg.getDurationDays()).append(" ngày\n")
              .append("- Số buổi PT: ").append(pkg.getPtSessionsIncluded()).append(" buổi\n")
              .append("- Mô tả: ").append(pkg.getDescription()).append("\n\n");
        }

        sb.append("Bạn vui lòng liên hệ lễ tân để được tư vấn chuyên sâu hơn nhé!");
        return new ChatResponse(sb.toString(), null, null);
    }

    /**
     * Phase 3 — Deterministic Reply: Chỉ giữ lại các hướng dẫn thao tác app nhanh.
     * ĐÃ LOẠI BỎ: Bắt từ khóa "goi nao", "danh sach goi", "bang gia", "gia goi", "goi tap"
     * và logic extractBudget() để nhường toàn quyền tư vấn gói tập cho Gemini AI.
     */
    private String deterministicReply(String message, MemberSubscription subscription) {
        String query = normalize(message);

        if (hasAny(query, "xin chao", "chao", "hello", "ban giup duoc gi")) {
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
        if (hasAny(query, "dia chi", "hotline", "gio mo cua", "dong cua", "ngay le")) {
            return "Mình chưa có thông tin liên hệ hoặc giờ hoạt động chính thức đã được xác nhận. Bạn hãy hỏi lễ tân trước khi đến.";
        }
        // KHÔNG còn bắt từ khóa "goi nao", "bang gia", "goi tap" hay extractBudget ở đây nữa.
        // Mọi câu hỏi tư vấn gói dịch vụ sẽ được chuyển xuống AI xử lý.
        return null;
    }

    private String formatPrice(BigDecimal amount) {
        return String.format(Locale.forLanguageTag("vi-VN"), "%,.0fđ", amount);
    }

    private boolean hasAny(String value, String... keywords) {
        for (String keyword : keywords) if (value.contains(keyword)) return true;
        return false;
    }

    private String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).trim();
    }
}
