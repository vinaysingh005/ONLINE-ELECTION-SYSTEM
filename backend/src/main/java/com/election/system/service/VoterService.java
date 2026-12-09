package com.election.system.service;

import com.election.system.dto.VoterDtos.*;
import com.election.system.entity.User;
import com.election.system.entity.Voter;
import com.election.system.entity.enums.AccountStatus;
import com.election.system.entity.enums.EligibilityStatus;
import com.election.system.entity.enums.NotificationType;
import com.election.system.exception.ResourceNotFoundException;
import com.election.system.repository.UserRepository;
import com.election.system.repository.VoterRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class VoterService {

    private final VoterRepository voterRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public VoterService(
            VoterRepository voterRepository,
            UserRepository userRepository,
            AuditLogService auditLogService,
            NotificationService notificationService
    ) {
        this.voterRepository = voterRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public Page<VoterDto> searchVoters(
            String search,
            EligibilityStatus eligibility,
            AccountStatus accountStatus,
            Pageable pageable
    ) {
        return voterRepository.searchVoters(search, eligibility, accountStatus, pageable)
                .map(this::toDto);
    }

    @Transactional(readOnly = true)
    public VoterDto getVoter(Long voterId) {
        Voter voter = voterRepository.findById(voterId)
                .orElseThrow(() -> new ResourceNotFoundException("Voter not found with ID " + voterId));
        return toDto(voter);
    }

    @Transactional
    public VoterDto verifyEligibility(Long voterId, VerifyEligibilityRequest request, Long adminUserId) {
        Voter voter = voterRepository.findById(voterId)
                .orElseThrow(() -> new ResourceNotFoundException("Voter not found with ID " + voterId));
        User admin = userRepository.findById(adminUserId).orElse(null);

        voter.setEligibilityStatus(request.eligibilityStatus());
        voter.setVerifiedBy(admin);
        voter.setVerifiedAt(Instant.now());
        voter.setRejectionReason(
                request.eligibilityStatus() == EligibilityStatus.REJECTED ? request.reason() : null
        );
        voter = voterRepository.save(voter);

        auditLogService.log(admin, "VOTER_ELIGIBILITY_UPDATED", "VOTER", String.valueOf(voterId),
                "Updated eligibility of " + voter.getVoterIdNumber() + " to " + request.eligibilityStatus());

        NotificationType type = request.eligibilityStatus() == EligibilityStatus.VERIFIED
                ? NotificationType.SUCCESS
                : NotificationType.WARNING;
        String msg = request.eligibilityStatus() == EligibilityStatus.VERIFIED
                ? "Your voter registration (" + voter.getVoterIdNumber() + ") has been verified. You can now vote in active elections."
                : "Your voter eligibility status was updated to " + request.eligibilityStatus()
                + (request.reason() != null && !request.reason().isBlank() ? ": " + request.reason() : ".");
        notificationService.notifyUser(voter.getUser(), "Voter Eligibility Update", msg, type);

        return toDto(voter);
    }

    @Transactional
    public VoterDto updateAccountStatus(Long voterId, UpdateAccountStatusRequest request, Long adminUserId) {
        Voter voter = voterRepository.findById(voterId)
                .orElseThrow(() -> new ResourceNotFoundException("Voter not found with ID " + voterId));
        User user = voter.getUser();
        user.setStatus(request.status());
        userRepository.save(user);

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "VOTER_ACCOUNT_STATUS_UPDATED", "USER", String.valueOf(user.getId()),
                "Updated account status of " + user.getEmail() + " to " + request.status());

        return toDto(voter);
    }

    public VoterDto toDto(Voter voter) {
        User u = voter.getUser();
        return new VoterDto(
                voter.getId(),
                u.getId(),
                u.getFullName(),
                u.getEmail(),
                voter.getVoterIdNumber(),
                voter.getDateOfBirth(),
                voter.getNationalIdLast4(),
                voter.getPhone(),
                voter.getAddress(),
                voter.getEligibilityStatus(),
                u.getStatus(),
                voter.getVerifiedAt(),
                voter.getRejectionReason(),
                voter.getCreatedAt()
        );
    }
}
