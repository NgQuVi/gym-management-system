package com.gymmanagement.api.member.service;

import com.gymmanagement.api.auth.domain.AppUser;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.member.domain.MemberProfile;
import com.gymmanagement.api.member.dto.MemberProfileResponse;
import com.gymmanagement.api.member.repository.MemberProfileRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberService {
    private final MemberProfileRepository memberProfileRepository;
    private final AppUserRepository appUserRepository;

    public MemberService(MemberProfileRepository memberProfileRepository, AppUserRepository appUserRepository) {
        this.memberProfileRepository = memberProfileRepository;
        this.appUserRepository = appUserRepository;
    }

    @Transactional
    public MemberProfileResponse getMyProfile(UUID userId) {
        MemberProfile profile = memberProfileRepository.findById(userId)
                .orElseGet(() -> {
                    AppUser user = appUserRepository.findById(userId)
                            .orElseThrow(() -> new IllegalArgumentException("User not found"));
                    MemberProfile newProfile = new MemberProfile(user, "Chưa cập nhật");
                    return memberProfileRepository.save(newProfile);
                });
        return MemberProfileResponse.from(profile);
    }
}
