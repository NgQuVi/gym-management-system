package com.gymmanagement.api.chat.dto;

import com.gymmanagement.api.membership.dto.MembershipPackageResponse;
import java.util.List;

public record ChatResponse(
        String answer,
        List<String> suggestedQuestions,
        List<MembershipPackageResponse> suggestedPackages) {
}
