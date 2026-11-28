package com.gymmanagement.api.trainer.repository;

import com.gymmanagement.api.trainer.entity.Trainer;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainerRepository extends JpaRepository<Trainer, UUID> {
    @Override
    @EntityGraph(attributePaths = "account")
    List<Trainer> findAll();

    @Override
    @EntityGraph(attributePaths = "account")
    Optional<Trainer> findById(UUID id);

    @EntityGraph(attributePaths = "account")
    Optional<Trainer> findByAccountId(UUID accountId);

    @EntityGraph(attributePaths = "account")
    List<Trainer> findBySpecializationContainingIgnoreCase(String specialization);

    boolean existsByEmployeeCode(String employeeCode);
    boolean existsByEmployeeCodeAndIdNot(String employeeCode, UUID id);
}
