package com.gymmanagement.api.member.service;

import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.entity.UserRole;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.auth.service.TemporaryPasswordGenerator;
import com.gymmanagement.api.auth.service.email.EmailService;
import com.gymmanagement.api.member.entity.AccountStatus;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.entity.MembershipStatus;
import com.gymmanagement.api.member.dto.CreateMemberRequest;
import com.gymmanagement.api.member.dto.MemberResponse;
import com.gymmanagement.api.member.dto.UpdateMemberRequest;
import com.gymmanagement.api.member.dto.MemberProfileResponse;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.shared.exception.DuplicateResourceException;
import com.gymmanagement.api.shared.exception.ResourceNotFoundException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gymmanagement.api.measurement.repository.BodyMeasurementRepository;
import com.gymmanagement.api.measurement.entity.BodyMeasurement;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.membership.entity.SubscriptionStatus;
import com.gymmanagement.api.membership.entity.MemberSubscription;

@Service
public class MemberService {
    private final MemberRepository memberRepository;
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TemporaryPasswordGenerator passwordGenerator;
    private final EmailService emailService;
    private final BodyMeasurementRepository measurementRepository;
    private final MemberSubscriptionRepository subscriptionRepository;

    public MemberService(
            MemberRepository memberRepository,
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            TemporaryPasswordGenerator passwordGenerator,
            EmailService emailService,
            BodyMeasurementRepository measurementRepository,
            MemberSubscriptionRepository subscriptionRepository) {
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordGenerator = passwordGenerator;
        this.emailService = emailService;
        this.measurementRepository = measurementRepository;
        this.subscriptionRepository = subscriptionRepository;
    }

    @Transactional(readOnly = true)
    public MemberProfileResponse getMyProfile(UUID userId) {
        Member member = memberRepository.findByAccountId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found or is not a member"));
        var measurements = measurementRepository.findByMemberIdOrderByMeasuredAtDesc(member.getId());
        BodyMeasurement latestMeasurement = measurements.isEmpty() ? null : measurements.get(0);
        
        MemberSubscription activeSub = subscriptionRepository.findByMemberIdAndStatusInOrderByEndDateDesc(
                member.getId(), 
                List.of(SubscriptionStatus.ACTIVE, SubscriptionStatus.ON_HOLD)
        ).stream().findFirst().orElse(null);
                
        return MemberProfileResponse.from(member, latestMeasurement, activeSub);
    }

    @Transactional
    public MemberResponse createMember(CreateMemberRequest request) {
        String phone = request.phone().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String citizenId = cleanOptional(request.citizenId());
        ensureUniqueForCreate(phone, email, citizenId);

        String temporaryPassword = passwordGenerator.generate();
        try {
            AppUser account = userRepository.saveAndFlush(new AppUser(
                    phone,
                    email,
                    passwordEncoder.encode(temporaryPassword),
                    UserRole.MEMBER,
                    true));
            account.setDisplayName(request.fullName().trim());
            Member member = memberRepository.saveAndFlush(new Member(
                    request.fullName().trim(),
                    phone,
                    email,
                    request.birthDate(),
                    request.gender(),
                    citizenId,
                    cleanOptional(request.address()),
                    cleanOptional(request.avatarUrl()),
                    account));
            emailService.sendTemporaryPassword(
                    email, member.getFullName(), phone, temporaryPassword);
            return MemberResponse.from(member);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateResourceException(
                    "Số điện thoại, email hoặc CCCD đã được sử dụng.", exception);
        }
    }

    @Transactional(readOnly = true)
    public Page<MemberResponse> findAll(
            String query,
            AccountStatus accountStatus,
            MembershipStatus membershipStatus,
            Pageable pageable) {
        return memberRepository.findAll(buildSpecification(query, accountStatus, membershipStatus), pageable)
                .map(MemberResponse::from);
    }

    @Transactional(readOnly = true)
    public MemberResponse findById(UUID memberId) {
        return MemberResponse.from(findMember(memberId));
    }

    @Transactional
    public MemberResponse updateMember(UUID memberId, UpdateMemberRequest request) {
        Member member = findMember(memberId);
        AppUser account = member.getAccount();
        String phone = request.phone().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String citizenId = cleanOptional(request.citizenId());

        if (userRepository.existsByPhoneAndIdNot(phone, account.getId())) {
            throw new DuplicateResourceException("Số điện thoại đã được sử dụng.");
        }
        if (userRepository.existsByEmailAndIdNot(email, account.getId())) {
            throw new DuplicateResourceException("Email đã được sử dụng.");
        }
        if (citizenId != null && memberRepository.existsByCitizenIdAndIdNot(citizenId, memberId)) {
            throw new DuplicateResourceException("CCCD đã được sử dụng.");
        }

        account.setPhone(phone);
        account.setEmail(email);
        account.setDisplayName(request.fullName().trim());
        member.updateProfile(
                request.fullName().trim(),
                phone,
                email,
                request.birthDate(),
                request.gender(),
                citizenId,
                cleanOptional(request.address()),
                cleanOptional(request.avatarUrl()),
                cleanOptional(request.notes()));
        return MemberResponse.from(member);
    }

    @Transactional
    public MemberResponse updateActiveStatus(UUID memberId, boolean active) {
        Member member = findMember(memberId);
        member.setActive(active);
        return MemberResponse.from(member);
    }

    private void ensureUniqueForCreate(String phone, String email, String citizenId) {
        if (userRepository.existsByPhone(phone)) {
            throw new DuplicateResourceException("Số điện thoại đã được sử dụng.");
        }
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email đã được sử dụng.");
        }
        if (citizenId != null && memberRepository.existsByCitizenId(citizenId)) {
            throw new DuplicateResourceException("CCCD đã được sử dụng.");
        }
    }

    private Member findMember(UUID memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hội viên."));
    }

    public Member getMemberEntityByAccountId(UUID accountId) {
        return memberRepository.findByAccountId(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hội viên."));
    }

    private Specification<Member> buildSpecification(
            String query, AccountStatus accountStatus, MembershipStatus membershipStatus) {
        var specifications = new ArrayList<Specification<Member>>();
        if (query != null && !query.isBlank()) {
            String keyword = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
            specifications.add((root, criteriaQuery, builder) -> builder.or(
                    builder.like(builder.lower(root.get("fullName")), keyword),
                    builder.like(builder.lower(root.get("phone")), keyword),
                    builder.like(builder.lower(root.get("email")), keyword),
                    builder.like(builder.lower(root.get("citizenId")), keyword)));
        }
        if (accountStatus != null) {
            specifications.add(accountStatusSpecification(accountStatus));
        }
        if (membershipStatus != null) {
            specifications.add(membershipStatusSpecification(membershipStatus));
        }
        return Specification.allOf(specifications);
    }

    private Specification<Member> accountStatusSpecification(AccountStatus status) {
        return (root, query, builder) -> switch (status) {
            case ACTIVE -> builder.isTrue(root.get("active"));
            case ON_HOLD -> builder.isFalse(root.get("active"));
        };
    }

    private Specification<Member> membershipStatusSpecification(MembershipStatus status) {
        LocalDate today = LocalDate.now();
        return (root, query, builder) -> switch (status) {
            case NO_PACKAGE -> builder.isNull(root.get("membershipEndDate"));
            case ACTIVE -> builder.greaterThan(root.get("membershipEndDate"), today.plusDays(7));
            case EXPIRING_SOON -> builder.between(root.get("membershipEndDate"), today, today.plusDays(7));
            case EXPIRED -> builder.lessThan(root.get("membershipEndDate"), today);
        };
    }

    private String cleanOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
