package com.election.system.dto;

import com.election.system.entity.enums.AccountStatus;
import com.election.system.entity.enums.EligibilityStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;

public class VoterDtos {

    public record VoterDto(
            Long id,
            Long userId,
            String fullName,
            String email,
            String voterIdNumber,
            LocalDate dateOfBirth,
            String nationalIdLast4,
            String phone,
            String address,
            EligibilityStatus eligibilityStatus,
            AccountStatus accountStatus,
            Instant verifiedAt,
            String rejectionReason,
            Instant createdAt
    ) {}

    public record VerifyEligibilityRequest(
            @NotNull(message = "Eligibility status is required")
            EligibilityStatus eligibilityStatus,

            @Size(max = 255)
            String reason
    ) {}

    public record UpdateAccountStatusRequest(
            @NotNull(message = "Account status is required")
            AccountStatus status
    ) {}
}
