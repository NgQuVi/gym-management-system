package com.gymmanagement.api.membership.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record MembershipPackageRequest(
        @NotBlank(message = "Mã gói không được để trống")
        String packageCode,
        
        @NotBlank(message = "Tên gói không được để trống")
        String name,
        
        @NotBlank(message = "Mô tả không được để trống")
        String description,
        
        @NotNull(message = "Thời hạn không được để trống")
        @Min(value = 1, message = "Thời hạn phải lớn hơn 0")
        Integer durationDays,
        
        @NotNull(message = "Giá không được để trống")
        @Min(value = 0, message = "Giá không được âm")
        BigDecimal price,
        
        @NotNull(message = "Số buổi PT không được để trống")
        @Min(value = 0, message = "Số buổi PT không được âm")
        Integer ptSessionsIncluded
) {
}
