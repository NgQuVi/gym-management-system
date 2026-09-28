package com.gymmanagement.api.measurement.service;

import com.gymmanagement.api.measurement.dto.BodyMeasurementResponse;
import com.gymmanagement.api.measurement.repository.BodyMeasurementRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BodyMeasurementService {
    private final BodyMeasurementRepository measurementRepository;

    public BodyMeasurementService(BodyMeasurementRepository measurementRepository) {
        this.measurementRepository = measurementRepository;
    }

    @Transactional(readOnly = true)
    public List<BodyMeasurementResponse> findByMember(UUID memberId) {
        return measurementRepository
                .findByMemberIdOrderByMeasuredAtDesc(memberId)
                .stream()
                .map(BodyMeasurementResponse::from)
                .toList();
    }
}
