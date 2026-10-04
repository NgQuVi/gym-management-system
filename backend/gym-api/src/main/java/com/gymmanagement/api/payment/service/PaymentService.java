package com.gymmanagement.api.payment.service;

import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.membership.entity.MemberSubscription;
import com.gymmanagement.api.membership.entity.MembershipPackage;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import com.gymmanagement.api.payment.config.PaymentConfig;
import com.gymmanagement.api.shared.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.*;

@Service
public class PaymentService {
    private final PaymentConfig paymentConfig;
    private final MemberSubscriptionRepository subscriptionRepository;
    private final MembershipPackageRepository packageRepository;
    private final MemberRepository memberRepository;
    private final AppUserRepository userRepository;

    public PaymentService(
            PaymentConfig paymentConfig,
            MemberSubscriptionRepository subscriptionRepository,
            MembershipPackageRepository packageRepository,
            MemberRepository memberRepository,
            AppUserRepository userRepository) {
        this.paymentConfig = paymentConfig;
        this.subscriptionRepository = subscriptionRepository;
        this.packageRepository = packageRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public String createPaymentUrl(UUID packageId, UUID memberAccountId, HttpServletRequest request) {
        Member member = memberRepository.findByAccountId(memberAccountId)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));
        
        MembershipPackage membershipPackage = packageRepository.findById(packageId)
                .orElseThrow(() -> new ResourceNotFoundException("Package not found"));

        AppUser account = userRepository.findById(memberAccountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusDays(membershipPackage.getDurationDays());
        
        MemberSubscription pendingSub = new MemberSubscription(
                member, membershipPackage, account, startDate, endDate, SubscriptionStatus.PENDING);
        pendingSub = subscriptionRepository.save(pendingSub);

        long amount = membershipPackage.getPrice().longValue() * 100;
        String vnp_TxnRef = pendingSub.getId().toString();
        String vnp_IpAddr = paymentConfig.getIpAddress(request);
        
        Map<String, String> vnp_Params = new HashMap<>();
        vnp_Params.put("vnp_Version", "2.1.0");
        vnp_Params.put("vnp_Command", "pay");
        vnp_Params.put("vnp_TmnCode", paymentConfig.getTmnCode());
        vnp_Params.put("vnp_Amount", String.valueOf(amount));
        vnp_Params.put("vnp_CurrCode", "VND");
        vnp_Params.put("vnp_TxnRef", vnp_TxnRef);
        vnp_Params.put("vnp_OrderInfo", "Thanh toan goi tap " + membershipPackage.getName());
        vnp_Params.put("vnp_OrderType", "other");
        vnp_Params.put("vnp_Locale", "vn");
        vnp_Params.put("vnp_ReturnUrl", paymentConfig.getReturnUrl());
        vnp_Params.put("vnp_IpAddr", vnp_IpAddr);

        Calendar cld = Calendar.getInstance(TimeZone.getTimeZone("Etc/GMT+7"));
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
        String vnp_CreateDate = formatter.format(cld.getTime());
        vnp_Params.put("vnp_CreateDate", vnp_CreateDate);

        cld.add(Calendar.MINUTE, 15);
        String vnp_ExpireDate = formatter.format(cld.getTime());
        vnp_Params.put("vnp_ExpireDate", vnp_ExpireDate);

        List<String> fieldNames = new ArrayList<>(vnp_Params.keySet());
        Collections.sort(fieldNames);
        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();
        
        try {
            Iterator<String> itr = fieldNames.iterator();
            while (itr.hasNext()) {
                String fieldName = itr.next();
                String fieldValue = vnp_Params.get(fieldName);
                if ((fieldValue != null) && (fieldValue.length() > 0)) {
                    hashData.append(fieldName);
                    hashData.append('=');
                    hashData.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII.toString()));
                    query.append(URLEncoder.encode(fieldName, StandardCharsets.US_ASCII.toString()));
                    query.append('=');
                    query.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII.toString()));
                    if (itr.hasNext()) {
                        query.append('&');
                        hashData.append('&');
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Error encoding params", e);
        }

        String queryUrl = query.toString();
        String vnp_SecureHash = paymentConfig.hmacSHA512(paymentConfig.getHashSecret(), hashData.toString());
        queryUrl += "&vnp_SecureHash=" + vnp_SecureHash;
        return paymentConfig.getPayUrl() + "?" + queryUrl;
    }

    @Transactional
    public boolean processReturn(Map<String, String> queryParams) {
        String vnp_SecureHash = queryParams.get("vnp_SecureHash");
        if (vnp_SecureHash == null) return false;

        Map<String, String> params = new HashMap<>(queryParams);
        params.remove("vnp_SecureHash");
        params.remove("vnp_SecureHashType");

        List<String> fieldNames = new ArrayList<>(params.keySet());
        Collections.sort(fieldNames);
        StringBuilder hashData = new StringBuilder();
        try {
            Iterator<String> itr = fieldNames.iterator();
            while (itr.hasNext()) {
                String fieldName = itr.next();
                String fieldValue = params.get(fieldName);
                if ((fieldValue != null) && (fieldValue.length() > 0)) {
                    hashData.append(fieldName);
                    hashData.append('=');
                    hashData.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII.toString()));
                    if (itr.hasNext()) {
                        hashData.append('&');
                    }
                }
            }
        } catch (Exception e) {
            return false;
        }

        String signValue = paymentConfig.hmacSHA512(paymentConfig.getHashSecret(), hashData.toString());
        if (!signValue.equals(vnp_SecureHash)) {
            return false;
        }

        String responseCode = queryParams.get("vnp_ResponseCode");
        String txnRef = queryParams.get("vnp_TxnRef");
        
        if ("00".equals(responseCode)) {
            MemberSubscription sub = subscriptionRepository.findById(UUID.fromString(txnRef)).orElse(null);
            if (sub != null && sub.getStatus() == SubscriptionStatus.PENDING) {
                sub.setStatus(SubscriptionStatus.ACTIVE);
                subscriptionRepository.save(sub);
                return true;
            }
        }
        return false;
    }
}
