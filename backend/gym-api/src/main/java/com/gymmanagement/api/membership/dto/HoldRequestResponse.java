package com.gymmanagement.api.membership.dto;

import com.gymmanagement.api.membership.entity.HoldRequest;
import com.gymmanagement.api.membership.entity.HoldRequestStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record HoldRequestResponse(
        UUID id,
        UUID memberId,
        String memberName,
        String reason,
        LocalDate startDate,
        LocalDate endDate,
        HoldRequestStatus status,
        Instant submittedAt
) {
    public static HoldRequestResponse from(HoldRequest request) {
        return new HoldRequestResponse(
                request.getId(),
                request.getSubscription().getMember().getId(),
                request.getSubscription().getMember().getFullName(),
                request.getReason(),
                request.getRequestedStartDate(),
                request.getRequestedEndDate(),
                request.getStatus(),
                request.getSubmittedAt()
        );
    }
}
