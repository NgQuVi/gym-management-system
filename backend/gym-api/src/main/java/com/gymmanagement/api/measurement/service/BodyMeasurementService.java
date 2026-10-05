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

    @Transactional
    public BodyMeasurementResponse createMeasurement(
            com.gymmanagement.api.member.entity.Member member,
            com.gymmanagement.api.measurement.dto.CreateBodyMeasurementRequest request,
            com.gymmanagement.api.trainer.entity.Trainer enteredBy) {
        
        com.gymmanagement.api.measurement.entity.BodyMeasurement measurement = 
                new com.gymmanagement.api.measurement.entity.BodyMeasurement(
                        member,
                        enteredBy,
                        null,
                        java.time.Instant.now(),
                        request.weightKg(),
                        request.bodyFatPercent(),
                        request.muscleMassKg(),
                        request.bodyWaterPercent(),
                        request.proteinPercent(),
                        request.note()
                );
        
        measurement = measurementRepository.save(measurement);
        return BodyMeasurementResponse.from(measurement);
    }
}
