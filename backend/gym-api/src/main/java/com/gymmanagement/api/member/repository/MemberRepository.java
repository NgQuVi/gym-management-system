package com.gymmanagement.api.member.repository;

import com.gymmanagement.api.member.entity.Member;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MemberRepository extends JpaRepository<Member, UUID>, JpaSpecificationExecutor<Member> {
    Optional<Member> findByMemberCode(String memberCode);
    Optional<Member> findByAccountId(UUID accountId);
    Optional<Member> findByPhone(String phone);
    boolean existsByCitizenId(String citizenId);
    boolean existsByCitizenIdAndIdNot(String citizenId, UUID id);
}
