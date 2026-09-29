package com.gymmanagement.api.member.repository;

import com.gymmanagement.api.member.domain.MemberProfile;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MemberProfileRepository extends JpaRepository<MemberProfile, UUID> {
}
