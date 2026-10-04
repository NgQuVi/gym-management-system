package com.gymmanagement.api.payment.controller;

import com.gymmanagement.api.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/vnpay/create-url")
    @PreAuthorize("hasRole('MEMBER')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Tạo URL thanh toán VNPay")
    public ResponseEntity<Map<String, String>> createPaymentUrl(
            @RequestParam UUID packageId,
            Authentication authentication,
            HttpServletRequest request) {
        UUID accountId = UUID.fromString(authentication.getName());
        String url = paymentService.createPaymentUrl(packageId, accountId, request);
        return ResponseEntity.ok(Map.of("url", url));
    }

    @GetMapping("/vnpay/return")
    @Operation(summary = "Xử lý kết quả trả về từ VNPay")
    public ResponseEntity<String> vnpayReturn(@RequestParam Map<String, String> queryParams) {
        boolean success = paymentService.processReturn(queryParams);
        if (success) {
            return ResponseEntity.ok("Thanh toán thành công. Gói tập đã được kích hoạt.");
        } else {
            return ResponseEntity.badRequest().body("Thanh toán thất bại hoặc chữ ký không hợp lệ.");
        }
    }
}
