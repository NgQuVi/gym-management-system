package com.gymmanagement.api.member.service;

import com.gymmanagement.api.auth.domain.AppUser;
import com.gymmanagement.api.auth.domain.UserRole;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.member.domain.Member;
import com.gymmanagement.api.member.dto.CreateMemberRequest;
import com.gymmanagement.api.member.dto.MemberResponse;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.shared.exception.DuplicateResourceException;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberService {
    private final MemberRepository memberRepository;
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public MemberService(
            MemberRepository memberRepository,
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public MemberResponse createMember(CreateMemberRequest request) {
        String phone = request.phone().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByPhone(phone)) {
            throw new DuplicateResourceException("Số điện thoại đã được sử dụng.");
        }
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email đã được sử dụng.");
        }

        try {
            AppUser account = userRepository.saveAndFlush(new AppUser(
                    phone,
                    email,
                    passwordEncoder.encode(request.password()),
                    UserRole.MEMBER,
                    true));
            Member member = memberRepository.saveAndFlush(new Member(
                    request.fullName().trim(), phone, email, account));
            return MemberResponse.from(member);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateResourceException("Số điện thoại hoặc email đã được sử dụng.", exception);
        }
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> findAll() {
        return memberRepository.findAll().stream().map(MemberResponse::from).toList();
    }
}
