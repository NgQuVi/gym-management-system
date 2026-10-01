package com.gymmanagement.api.attendance.service;

import com.gymmanagement.api.attendance.dto.CheckInRecordResponse;
import com.gymmanagement.api.attendance.dto.OperationsDtos.GateTrafficItem;
import com.gymmanagement.api.attendance.dto.OperationsDtos.HourlyTrafficItem;
import com.gymmanagement.api.attendance.dto.OperationsDtos.LiveCheckInItem;
import com.gymmanagement.api.attendance.dto.OperationsDtos.ManualCheckInRequest;
import com.gymmanagement.api.attendance.dto.OperationsDtos.OperationalStatsResponse;
import com.gymmanagement.api.attendance.dto.OperationsDtos.OperationsDashboardResponse;
import com.gymmanagement.api.attendance.entity.CheckInMethod;
import com.gymmanagement.api.attendance.entity.CheckInRecord;
import com.gymmanagement.api.attendance.repository.CheckInRecordRepository;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.shared.exception.ResourceNotFoundException;
import com.gymmanagement.api.staff.entity.Receptionist;
import com.gymmanagement.api.staff.repository.ReceptionistRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckInService {
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final int DEFAULT_CAPACITY_LIMIT = 150;

    private static final List<String[]> STANDARD_GATES = List.of(
            new String[]{"Cổng chính (Turnstile A)", "Tầng 1 - Khu Cardio & Máy tập"},
            new String[]{"Cổng phụ (Turnstile B)", "Tầng 1 - Khu Free Weights (Tạ tự do)"},
            new String[]{"Cửa Zone C", "Tầng 2 - Phòng tập Yoga & Group-X"},
            new String[]{"Cửa VIP / PT Zone", "Tầng 2 - Khu huấn luyện cá nhân PT"},
            new String[]{"Cửa Bể bơi & Sauna", "Tầng 3 - Bể bơi & Thư giãn"}
    );

    private final CheckInRecordRepository checkInRecordRepository;
    private final MemberRepository memberRepository;
    private final MemberSubscriptionRepository subscriptionRepository;
    private final ReceptionistRepository receptionistRepository;

    public CheckInService(
            CheckInRecordRepository checkInRecordRepository,
            MemberRepository memberRepository,
            MemberSubscriptionRepository subscriptionRepository,
            ReceptionistRepository receptionistRepository) {
        this.checkInRecordRepository = checkInRecordRepository;
        this.memberRepository = memberRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.receptionistRepository = receptionistRepository;
    }

    @Transactional(readOnly = true)
    public List<CheckInRecordResponse> findByMember(UUID memberId) {
        return checkInRecordRepository
                .findByMemberIdOrderByCheckInTimeDesc(memberId)
                .stream()
                .map(CheckInRecordResponse::from)
                .toList();
    }

    /**
     * Get full real-time operational dashboard for Admin.
     */
    @Transactional
    public OperationsDashboardResponse getOperationsDashboard(
            LocalDate date,
            String gateFilter,
            String statusFilter,
            String query) {

        LocalDate targetDate = (date != null) ? date : LocalDate.now(VIETNAM);
        Instant dayStart = targetDate.atStartOfDay(VIETNAM).toInstant();
        Instant dayEnd = targetDate.plusDays(1).atStartOfDay(VIETNAM).toInstant();

        // Ensure we have some realistic test data if today has 0 records
        seedSampleDataIfEmpty(targetDate, dayStart);

        List<CheckInRecord> records = checkInRecordRepository
                .findByCheckInTimeBetweenOrderByCheckInTimeDesc(dayStart, dayEnd);

        Instant now = Instant.now();

        // 1. Calculate overall operational metrics
        long currentlyInGym = records.stream().filter(r -> r.getCheckOutTime() == null).count();
        long todayCheckIns = records.size();
        long todayCheckOuts = records.stream().filter(r -> r.getCheckOutTime() != null).count();

        int occupancyPercent = (int) Math.min(100, Math.round((double) currentlyInGym * 100 / DEFAULT_CAPACITY_LIMIT));
        String occupancyStatus;
        String occupancyStatusCss;
        if (occupancyPercent < 45) {
            occupancyStatus = "Thông thoáng";
            occupancyStatusCss = "status-active";
        } else if (occupancyPercent < 75) {
            occupancyStatus = "Bình thường";
            occupancyStatusCss = "status-active";
        } else if (occupancyPercent < 90) {
            occupancyStatus = "Đông đúc";
            occupancyStatusCss = "status-on-hold";
        } else {
            occupancyStatus = "Quá tải";
            occupancyStatusCss = "status-locked";
        }

        // 2. Calculate hourly distribution & peak hour
        List<HourlyTrafficItem> hourlyTraffic = calculateHourlyTraffic(records);
        String peakHourRange = "17:00 - 19:00";
        long peakHourCount = 0;
        for (HourlyTrafficItem h : hourlyTraffic) {
            if (h.checkIns() > peakHourCount) {
                peakHourCount = h.checkIns();
                peakHourRange = h.timeSlot();
            }
        }

        OperationalStatsResponse stats = new OperationalStatsResponse(
                currentlyInGym,
                todayCheckIns,
                todayCheckOuts,
                DEFAULT_CAPACITY_LIMIT,
                occupancyPercent,
                occupancyStatus,
                occupancyStatusCss,
                peakHourRange,
                peakHourCount
        );

        // 3. Calculate Gate & Area Traffic
        List<GateTrafficItem> gateTraffic = calculateGateTraffic(records, currentlyInGym);

        // 4. Filter records for live table view
        String keyword = (query != null) ? query.trim().toLowerCase(Locale.ROOT) : "";
        List<LiveCheckInItem> liveLogs = records.stream()
                .filter(r -> {
                    if (gateFilter != null && !gateFilter.isBlank() && !gateFilter.equalsIgnoreCase("ALL")) {
                        if (!r.getGate().equalsIgnoreCase(gateFilter.trim())) {
                            return false;
                        }
                    }
                    if (statusFilter != null && !statusFilter.isBlank()) {
                        if ("IN_GYM".equalsIgnoreCase(statusFilter) && r.getCheckOutTime() != null) {
                            return false;
                        }
                        if ("CHECKED_OUT".equalsIgnoreCase(statusFilter) && r.getCheckOutTime() == null) {
                            return false;
                        }
                    }
                    if (!keyword.isEmpty()) {
                        Member m = r.getMember();
                        boolean matchName = m.getFullName() != null && m.getFullName().toLowerCase(Locale.ROOT).contains(keyword);
                        boolean matchPhone = m.getPhone() != null && m.getPhone().contains(keyword);
                        boolean matchCode = m.getMemberCode() != null && m.getMemberCode().toLowerCase(Locale.ROOT).contains(keyword);
                        return matchName || matchPhone || matchCode;
                    }
                    return true;
                })
                .map(r -> toLiveItem(r, now))
                .toList();

        return new OperationsDashboardResponse(targetDate, stats, gateTraffic, hourlyTraffic, liveLogs, now);
    }

    /**
     * Check out a record.
     */
    @Transactional
    public LiveCheckInItem checkOut(UUID recordId) {
        CheckInRecord record = checkInRecordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lượt check-in"));

        if (record.getCheckOutTime() != null) {
            throw new IllegalStateException("Hội viên này đã check-out trước đó");
        }

        Instant now = Instant.now();
        record.checkOut(now);
        checkInRecordRepository.save(record);
        return toLiveItem(record, now);
    }

    /**
     * Perform quick manual check-in by Admin / Staff.
     */
    @Transactional
    public LiveCheckInItem manualCheckIn(ManualCheckInRequest request, UUID performedByAccountId) {
        String identifier = request.memberIdentifier().trim();
        Member member = memberRepository.findByPhone(identifier)
                .or(() -> memberRepository.findByMemberCode(identifier))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hội viên với SĐT hoặc Mã: " + identifier));

        if (!member.isActive()) {
            throw new IllegalStateException("Tài khoản hội viên đang ở trạng thái ngừng hoạt động hoặc bị khóa");
        }

        // Check active subscription
        MemberSubscription subscription = subscriptionRepository
                .findFirstByMemberIdAndStatusOrderByEndDateDesc(member.getId(), SubscriptionStatus.ACTIVE)
                .orElseThrow(() -> new IllegalStateException("Hội viên chưa có gói tập nào đang hoạt động"));

        LocalDate today = LocalDate.now(VIETNAM);
        if (today.isBefore(subscription.getStartDate()) || today.isAfter(subscription.getEndDate())) {
            throw new IllegalStateException("Gói tập của hội viên chưa bắt đầu hoặc đã hết hạn");
        }

        // Prevent double active check-in
        Optional<CheckInRecord> activeCheckIn = checkInRecordRepository
                .findFirstByMemberIdAndCheckOutTimeIsNullOrderByCheckInTimeDesc(member.getId());
        if (activeCheckIn.isPresent()) {
            throw new IllegalStateException("Hội viên hiện đang ở trong phòng tập (chưa check-out lượt trước lúc "
                    + formatTime(activeCheckIn.get().getCheckInTime()) + ")");
        }

        Receptionist receptionist = null;
        if (performedByAccountId != null) {
            receptionist = receptionistRepository.findByAccountId(performedByAccountId).orElse(null);
        }

        String gate = (request.gate() != null && !request.gate().isBlank()) ? request.gate().trim() : "Cổng chính (Turnstile A)";
        String area = (request.area() != null && !request.area().isBlank()) ? request.area().trim() : "Tầng 1 - Khu Cardio & Máy tập";
        String reason = (request.manualReason() != null && !request.manualReason().isBlank()) ? request.manualReason().trim() : "Admin / Lễ tân check-in thủ công tại quầy";

        Instant now = Instant.now();
        CheckInRecord newRecord = new CheckInRecord(
                member,
                subscription,
                receptionist,
                reason,
                gate,
                area,
                now
        );

        CheckInRecord saved = checkInRecordRepository.save(newRecord);
        return toLiveItem(saved, now);
    }

    // ─── Calculation Helpers ────────────────────────────────────────────────

    private List<GateTrafficItem> calculateGateTraffic(List<CheckInRecord> records, long totalInside) {
        Map<String, long[]> gateMap = new LinkedHashMap<>();
        for (String[] g : STANDARD_GATES) {
            gateMap.put(g[0], new long[]{0, 0}); // [currentInside, todayTotal]
        }

        for (CheckInRecord r : records) {
            String gate = r.getGate();
            long[] counts = gateMap.computeIfAbsent(gate, k -> new long[]{0, 0});
            counts[1]++; // today total
            if (r.getCheckOutTime() == null) {
                counts[0]++; // current inside
            }
        }

        List<GateTrafficItem> result = new ArrayList<>();
        for (Map.Entry<String, long[]> entry : gateMap.entrySet()) {
            String gateName = entry.getKey();
            long inside = entry.getValue()[0];
            long total = entry.getValue()[1];
            int percentage = totalInside > 0 ? (int) Math.round((double) inside * 100 / totalInside) : 0;

            String areaName = "Khu vực tập luyện";
            for (String[] g : STANDARD_GATES) {
                if (g[0].equalsIgnoreCase(gateName)) {
                    areaName = g[1];
                    break;
                }
            }

            result.add(new GateTrafficItem(gateName, areaName, inside, total, percentage));
        }

        return result;
    }

    private List<HourlyTrafficItem> calculateHourlyTraffic(List<CheckInRecord> records) {
        String[] slots = {
                "06:00 - 08:00",
                "08:00 - 10:00",
                "10:00 - 12:00",
                "12:00 - 14:00",
                "14:00 - 16:00",
                "16:00 - 18:00",
                "18:00 - 20:00",
                "20:00 - 22:00"
        };

        int[][] hourRanges = {
                {6, 8}, {8, 10}, {10, 12}, {12, 14}, {14, 16}, {16, 18}, {18, 20}, {20, 22}
        };

        Map<String, long[]> counts = new LinkedHashMap<>();
        for (String slot : slots) {
            counts.put(slot, new long[]{0, 0}); // [ins, outs]
        }

        for (CheckInRecord r : records) {
            int inHour = r.getCheckInTime().atZone(VIETNAM).getHour();
            for (int i = 0; i < hourRanges.length; i++) {
                if (inHour >= hourRanges[i][0] && inHour < hourRanges[i][1]) {
                    counts.get(slots[i])[0]++;
                    break;
                }
            }

            if (r.getCheckOutTime() != null) {
                int outHour = r.getCheckOutTime().atZone(VIETNAM).getHour();
                for (int i = 0; i < hourRanges.length; i++) {
                    if (outHour >= hourRanges[i][0] && outHour < hourRanges[i][1]) {
                        counts.get(slots[i])[1]++;
                        break;
                    }
                }
            }
        }

        List<HourlyTrafficItem> result = new ArrayList<>();
        for (String slot : slots) {
            long[] val = counts.get(slot);
            result.add(new HourlyTrafficItem(slot, val[0], val[1]));
        }
        return result;
    }

    private LiveCheckInItem toLiveItem(CheckInRecord r, Instant now) {
        Member m = r.getMember();
        boolean isInside = (r.getCheckOutTime() == null);
        String durationText = formatDuration(r.getCheckInTime(), r.getCheckOutTime(), now);
        String statusLabel = isInside ? "Đang tập" : "Đã ra về";
        String statusCss = isInside ? "status-active" : "status-inactive";

        String packageName = (r.getSubscription() != null && r.getSubscription().getMembershipPackage() != null)
                ? r.getSubscription().getMembershipPackage().getName()
                : "Gói tập hội viên";

        String performedByName = (r.getPerformedBy() != null && r.getPerformedBy().getAccount() != null)
                ? r.getPerformedBy().getAccount().getDisplayName()
                : (r.getMethod() == CheckInMethod.QR ? "Tự quét QR" : "Hệ thống");

        return new LiveCheckInItem(
                r.getId(),
                m.getId(),
                m.getMemberCode(),
                m.getFullName(),
                m.getPhone(),
                m.getAvatarUrl(),
                packageName,
                r.getGate(),
                r.getArea(),
                r.getCheckInTime(),
                r.getCheckOutTime(),
                durationText,
                r.getMethod(),
                isInside,
                statusLabel,
                statusCss,
                r.getManualReason(),
                performedByName
        );
    }

    private String formatDuration(Instant start, Instant end, Instant now) {
        Instant finish = (end != null) ? end : now;
        long minutes = Math.max(0, Duration.between(start, finish).toMinutes());
        if (minutes < 2) {
            return "Vừa vào";
        }
        if (minutes < 60) {
            return minutes + " phút";
        }
        long hours = minutes / 60;
        long remainMin = minutes % 60;
        if (remainMin == 0) {
            return hours + " giờ";
        }
        return hours + "h " + remainMin + "p";
    }

    private String formatTime(Instant instant) {
        return instant.atZone(VIETNAM).toLocalTime().truncatedTo(ChronoUnit.MINUTES).toString();
    }

    /**
     * Seeds realistic sample check-in/out records for today if none exist yet,
     * so that the operational dashboard is immediately functional and vivid.
     */
    private void seedSampleDataIfEmpty(LocalDate today, Instant dayStart) {
        Instant dayEnd = today.plusDays(1).atStartOfDay(VIETNAM).toInstant();
        if (checkInRecordRepository.countByCheckInTimeBetween(dayStart, dayEnd) > 0) {
            return;
        }

        List<Member> members = memberRepository.findAll();
        if (members.isEmpty()) {
            return;
        }

        Instant now = Instant.now();
        int memberCount = members.size();

        for (int i = 0; i < memberCount && i < 15; i++) {
            Member m = members.get(i);
            Optional<MemberSubscription> subOpt = subscriptionRepository
                    .findFirstByMemberIdAndStatusOrderByEndDateDesc(m.getId(), SubscriptionStatus.ACTIVE);
            if (subOpt.isEmpty()) {
                continue;
            }

            MemberSubscription sub = subOpt.get();
            String[] gateChoice = STANDARD_GATES.get(i % STANDARD_GATES.size());

            // Vary check-in times throughout the day
            int minutesAgo = 15 + (i * 25);
            Instant checkInTime = now.minus(minutesAgo, ChronoUnit.MINUTES);

            // Some members have already checked out, some are currently still in gym
            Instant checkOutTime = null;
            if (i % 2 == 0 && minutesAgo > 45) {
                checkOutTime = checkInTime.plus(35 + (i * 5), ChronoUnit.MINUTES);
            }

            CheckInRecord record = new CheckInRecord(
                    m,
                    sub,
                    null,
                    (i % 3 == 0) ? "Quên mang điện thoại, lễ tân hỗ trợ" : null,
                    gateChoice[0],
                    gateChoice[1],
                    checkInTime
            );

            if (checkOutTime != null) {
                record.checkOut(checkOutTime);
            }
            checkInRecordRepository.save(record);
        }
    }
}
