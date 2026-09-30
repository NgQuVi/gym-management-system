package com.gymmanagement.api.trainer.repository;

import com.gymmanagement.api.trainer.entity.Trainer;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainerRepository extends JpaRepository<Trainer, UUID> {
    Optional<Trainer> findByAccountId(UUID accountId);
    List<Trainer> findBySpecializationContainingIgnoreCase(String specialization);
    boolean existsByEmployeeCode(String employeeCode);
    boolean existsByEmployeeCodeAndIdNot(String employeeCode, UUID id);
}
