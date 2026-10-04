package com.gymmanagement.api.attendance.controller;

import com.gymmanagement.api.attendance.service.QRCodeService;
import com.gymmanagement.api.attendance.service.QRCodeService.CheckInResult;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/turnstile")
public class TurnstileController {

    private final QRCodeService qrCodeService;

    public TurnstileController(QRCodeService qrCodeService) {
        this.qrCodeService = qrCodeService;
    }

    @PostMapping("/scan")
    @Operation(summary = "Xác thực mã QR từ cửa xoay (Turnstile)")
    public ResponseEntity<CheckInResult> scanQRCode(@RequestBody Map<String, String> payload) {
        String tokenHash = payload.get("token");
        String gate = payload.get("gate");
        if (tokenHash == null || tokenHash.isBlank()) {
            return ResponseEntity.badRequest().body(new CheckInResult(false, "Token không hợp lệ", null, false));
        }

        try {
            CheckInResult result = qrCodeService.processTurnstileCheckIn(tokenHash, gate);
            return ResponseEntity.ok(result);
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(new CheckInResult(false, e.getMessage(), null, false));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(new CheckInResult(false, "Lỗi hệ thống: " + e.getMessage(), null, false));
        }
    }
}
