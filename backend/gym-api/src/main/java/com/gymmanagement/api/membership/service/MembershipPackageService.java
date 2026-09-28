package com.gymmanagement.api.membership.service;

import com.gymmanagement.api.membership.dto.MembershipPackageResponse;
import com.gymmanagement.api.membership.repository.MembershipPackageRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MembershipPackageService {
    private final MembershipPackageRepository packageRepository;

    public MembershipPackageService(MembershipPackageRepository packageRepository) {
        this.packageRepository = packageRepository;
    }

    @Transactional(readOnly = true)
    public List<MembershipPackageResponse> findAll() {
        return packageRepository.findAll(Sort.by(Sort.Direction.ASC, "name"))
                .stream()
                .map(MembershipPackageResponse::from)
                .toList();
    }
}
