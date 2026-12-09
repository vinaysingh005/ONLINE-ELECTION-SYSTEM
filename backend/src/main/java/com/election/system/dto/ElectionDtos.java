package com.election.system.dto;

import com.election.system.entity.enums.ElectionCandidateStatus;
import com.election.system.entity.enums.ElectionStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public class ElectionDtos {

    public record ElectionRequest(
            @NotBlank(message = "Election title is required")
            @Size(min = 3, max = 180, message = "Title must be between 3 and 180 characters")
            String title,

            @NotBlank(message = "Election description is required")
            @Size(min = 10, max = 5000, message = "Description must be between 10 and 5000 characters")
            String description,

            @NotBlank(message = "Election type is required")
            @Size(max = 80)
            String electionType,

            @NotNull(message = "Start date is required")
            LocalDateTime startDate,

            @NotNull(message = "End date is required")
            LocalDateTime endDate,

            ElectionStatus status,

            Boolean publishResults
    ) {}

    public record AssignCandidateRequest(
            @NotNull(message = "Candidate ID is required")
            Long candidateId,

            @NotNull(message = "Ballot number is required")
            @Min(value = 1, message = "Ballot number must be at least 1")
            Integer ballotNumber,

            @NotBlank(message = "Position title is required")
            @Size(max = 120)
            String positionTitle
    ) {}

    public record ElectionCandidateDto(
            Long id,
            Long candidateId,
            String fullName,
            String partyName,
            String biography,
            String manifesto,
            String photoUrl,
            Integer ballotNumber,
            String positionTitle,
            ElectionCandidateStatus status
    ) {}

    public record ElectionDto(
            Long id,
            String title,
            String description,
            String electionType,
            LocalDateTime startDate,
            LocalDateTime endDate,
            ElectionStatus status,
            boolean publishResults,
            Instant resultsPublishedAt,
            long candidateCount,
            long totalVotesCast,
            Instant createdAt,
            Instant updatedAt,
            List<ElectionCandidateDto> candidates
    ) {}
}
