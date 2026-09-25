package com.gymmanagement.api.staff.repository;

import com.gymmanagement.api.staff.domain.Receptionist;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReceptionistRepository extends JpaRepository<Receptionist, UUID> {
    Optional<Receptionist> findByAccountId(UUID accountId);
}
