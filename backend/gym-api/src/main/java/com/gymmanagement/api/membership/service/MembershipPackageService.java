package com.gymmanagement.api.membership.service;

import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.membership.dto.MembershipPackageRequest;
import com.gymmanagement.api.membership.dto.MembershipPackageResponse;
import com.gymmanagement.api.membership.entity.MembershipPackage;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import com.gymmanagement.api.shared.exception.DuplicateResourceException;
import com.gymmanagement.api.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MembershipPackageService {
    private final MembershipPackageRepository packageRepository;
    private final AppUserRepository userRepository;

    public MembershipPackageService(MembershipPackageRepository packageRepository, AppUserRepository userRepository) {
        this.packageRepository = packageRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<MembershipPackageResponse> findAll() {
        return packageRepository.findAll(Sort.by(Sort.Direction.ASC, "name"))
                .stream()
                .map(MembershipPackageResponse::from)
                .toList();
    }

    @Transactional
    public MembershipPackageResponse create(MembershipPackageRequest request, UUID createdById) {
        if (packageRepository.existsByPackageCode(request.packageCode())) {
            throw new DuplicateResourceException("Mã gói đã tồn tại");
        }

        AppUser createdBy = userRepository.findById(createdById)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));

        MembershipPackage newPackage = new MembershipPackage(
                request.packageCode(),
                request.name(),
                request.description(),
                request.durationDays(),
                request.price(),
                request.ptSessionsIncluded(),
                createdBy
        );

        return MembershipPackageResponse.from(packageRepository.save(newPackage));
    }
}
