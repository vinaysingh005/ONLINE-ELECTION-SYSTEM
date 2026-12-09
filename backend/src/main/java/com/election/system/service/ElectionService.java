package com.election.system.service;

import com.election.system.dto.ElectionDtos.*;
import com.election.system.entity.Candidate;
import com.election.system.entity.Election;
import com.election.system.entity.ElectionCandidate;
import com.election.system.entity.User;
import com.election.system.entity.enums.CandidateStatus;
import com.election.system.entity.enums.ElectionCandidateStatus;
import com.election.system.entity.enums.ElectionStatus;
import com.election.system.exception.BadRequestException;
import com.election.system.exception.ConflictException;
import com.election.system.exception.ResourceNotFoundException;
import com.election.system.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ElectionService {

    private final ElectionRepository electionRepository;
    private final CandidateRepository candidateRepository;
    private final ElectionCandidateRepository electionCandidateRepository;
    private final VoteRepository voteRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final Clock clock;

    public ElectionService(
            ElectionRepository electionRepository,
            CandidateRepository candidateRepository,
            ElectionCandidateRepository electionCandidateRepository,
            VoteRepository voteRepository,
            UserRepository userRepository,
            AuditLogService auditLogService,
            Clock clock
    ) {
        this.electionRepository = electionRepository;
        this.candidateRepository = candidateRepository;
        this.electionCandidateRepository = electionCandidateRepository;
        this.voteRepository = voteRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.clock = clock;
    }

    @Transactional
    public ElectionDto createElection(ElectionRequest request, Long adminUserId) {
        validateDateRange(request.startDate(), request.endDate());
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));

        Election election = new Election();
        election.setTitle(request.title().trim());
        election.setDescription(request.description().trim());
        election.setElectionType(request.electionType().trim().toUpperCase());
        election.setStartDate(request.startDate());
        election.setEndDate(request.endDate());
        election.setCreatedBy(admin);
        election.setPublishResults(Boolean.TRUE.equals(request.publishResults()));

        ElectionStatus requestedStatus = request.status() != null ? request.status() : ElectionStatus.DRAFT;
        election.setStatus(resolveRequestedStatus(requestedStatus, request.startDate(), request.endDate()));

        election = electionRepository.save(election);
        auditLogService.log(admin, "ELECTION_CREATED", "ELECTION", String.valueOf(election.getId()),
                "Created election '" + election.getTitle() + "' with status " + election.getStatus());

        return toDto(election, true);
    }

    @Transactional
    public ElectionDto updateElection(Long electionId, ElectionRequest request, Long adminUserId) {
        validateDateRange(request.startDate(), request.endDate());
        Election election = findAndSync(electionId);
        User admin = userRepository.findById(adminUserId).orElse(null);

        if (election.getStatus() == ElectionStatus.COMPLETED) {
            throw new BadRequestException("Completed elections cannot be edited.");
        }

        election.setTitle(request.title().trim());
        election.setDescription(request.description().trim());
        election.setElectionType(request.electionType().trim().toUpperCase());
        election.setStartDate(request.startDate());
        election.setEndDate(request.endDate());

        if (request.status() != null) {
            election.setStatus(resolveRequestedStatus(request.status(), request.startDate(), request.endDate()));
        }
        if (request.publishResults() != null) {
            if (Boolean.TRUE.equals(request.publishResults()) && election.getStatus() != ElectionStatus.COMPLETED) {
                throw new BadRequestException("Results can only be published after the election is completed.");
            }
            election.setPublishResults(request.publishResults());
            election.setResultsPublishedAt(Boolean.TRUE.equals(request.publishResults()) ? Instant.now(clock) : null);
        }

        election = electionRepository.save(election);
        auditLogService.log(admin, "ELECTION_UPDATED", "ELECTION", String.valueOf(election.getId()),
                "Updated election '" + election.getTitle() + "'");

        return toDto(election, true);
    }

    @Transactional
    public void deleteDraftElection(Long electionId, Long adminUserId) {
        Election election = findAndSync(electionId);
        if (election.getStatus() != ElectionStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT elections can be deleted. Cancel or archive published elections instead.");
        }
        User admin = userRepository.findById(adminUserId).orElse(null);
        String title = election.getTitle();
        electionRepository.delete(election);
        auditLogService.log(admin, "ELECTION_DELETED", "ELECTION", String.valueOf(electionId),
                "Deleted draft election '" + title + "'");
    }

    @Transactional
    public ElectionDto publishElection(Long electionId, Long adminUserId) {
        Election election = findAndSync(electionId);
        if (election.getStatus() != ElectionStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT elections can be published.");
        }
        long approvedCandidates = electionCandidateRepository.countByElectionIdAndStatus(
                electionId, ElectionCandidateStatus.APPROVED);
        if (approvedCandidates < 2) {
            throw new BadRequestException("At least 2 approved candidates must be assigned before publishing an election.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (now.isAfter(election.getEndDate())) {
            throw new BadRequestException("Cannot publish an election whose end date has already passed.");
        }
        election.setStatus(now.isBefore(election.getStartDate()) ? ElectionStatus.UPCOMING : ElectionStatus.ACTIVE);
        election = electionRepository.save(election);

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "ELECTION_PUBLISHED", "ELECTION", String.valueOf(electionId),
                "Published election '" + election.getTitle() + "' -> " + election.getStatus());

        return toDto(election, true);
    }

    @Transactional
    public ElectionDto updateElectionStatus(Long electionId, ElectionStatus status, Long adminUserId) {
        Election election = findAndSync(electionId);
        if (status == ElectionStatus.ACTIVE || status == ElectionStatus.UPCOMING) {
            long approvedCandidates = electionCandidateRepository.countByElectionIdAndStatus(
                    electionId, ElectionCandidateStatus.APPROVED);
            if (approvedCandidates < 2) {
                throw new BadRequestException("At least 2 approved candidates are required to activate or schedule an election.");
            }
        }
        election.setStatus(status);
        election = electionRepository.save(election);

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "ELECTION_STATUS_CHANGED", "ELECTION", String.valueOf(electionId),
                "Changed status of '" + election.getTitle() + "' to " + status);

        return toDto(election, true);
    }

    @Transactional
    public ElectionDto setPublishResults(Long electionId, boolean publish, Long adminUserId) {
        Election election = findAndSync(electionId);
        if (publish && election.getStatus() != ElectionStatus.COMPLETED) {
            throw new BadRequestException("Results can only be published once the election status is COMPLETED.");
        }
        election.setPublishResults(publish);
        election.setResultsPublishedAt(publish ? Instant.now(clock) : null);
        election = electionRepository.save(election);

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, publish ? "RESULTS_PUBLISHED" : "RESULTS_UNPUBLISHED",
                "ELECTION", String.valueOf(electionId),
                (publish ? "Published" : "Unpublished") + " results for '" + election.getTitle() + "'");

        return toDto(election, true);
    }

    @Transactional
    public ElectionDto assignCandidate(Long electionId, AssignCandidateRequest request, Long adminUserId) {
        Election election = findAndSync(electionId);
        if (election.getStatus() == ElectionStatus.COMPLETED || election.getStatus() == ElectionStatus.CANCELLED) {
            throw new BadRequestException("Cannot assign candidates to a completed or cancelled election.");
        }

        Candidate candidate = candidateRepository.findById(request.candidateId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with ID " + request.candidateId()));
        if (candidate.getStatus() != CandidateStatus.ACTIVE) {
            throw new BadRequestException("Only ACTIVE candidates can be assigned to an election.");
        }

        if (electionCandidateRepository.existsByElectionIdAndCandidateId(electionId, request.candidateId())) {
            throw new ConflictException("Candidate is already assigned to this election.");
        }
        if (electionCandidateRepository.existsByElectionIdAndBallotNumber(electionId, request.ballotNumber())) {
            throw new ConflictException("Ballot number " + request.ballotNumber() + " is already taken in this election.");
        }

        ElectionCandidate ec = new ElectionCandidate();
        ec.setElection(election);
        ec.setCandidate(candidate);
        ec.setBallotNumber(request.ballotNumber());
        ec.setPositionTitle(request.positionTitle().trim());
        ec.setStatus(ElectionCandidateStatus.APPROVED);
        electionCandidateRepository.save(ec);

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "CANDIDATE_ASSIGNED", "ELECTION", String.valueOf(electionId),
                "Assigned candidate '" + candidate.getFullName() + "' (Ballot #" + request.ballotNumber() + ")");

        return toDto(election, true);
    }

    @Transactional
    public ElectionDto removeCandidate(Long electionId, Long candidateId, Long adminUserId) {
        Election election = findAndSync(electionId);
        if (election.getStatus() == ElectionStatus.ACTIVE && voteRepository.countByElectionId(electionId) > 0) {
            throw new BadRequestException("Cannot remove candidates after votes have already been cast in an active election.");
        }
        if (election.getStatus() == ElectionStatus.COMPLETED) {
            throw new BadRequestException("Cannot remove candidates from a completed election.");
        }

        ElectionCandidate ec = electionCandidateRepository.findByElectionIdAndCandidateId(electionId, candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate assignment not found in this election."));
        electionCandidateRepository.delete(ec);

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "CANDIDATE_REMOVED", "ELECTION", String.valueOf(electionId),
                "Removed candidate ID " + candidateId + " from election '" + election.getTitle() + "'");

        return toDto(election, true);
    }

    @Transactional
    public List<ElectionDto> listElections(boolean includeDrafts) {
        List<Election> elections = includeDrafts
                ? electionRepository.findAllByOrderByStartDateDesc()
                : electionRepository.findByStatusInOrderByStartDateAsc(
                        List.of(ElectionStatus.ACTIVE, ElectionStatus.UPCOMING, ElectionStatus.COMPLETED));

        return elections.stream()
                .map(this::syncStatusIfNeeded)
                .map(e -> toDto(e, false))
                .toList();
    }

    @Transactional
    public ElectionDto getElectionDetails(Long electionId, boolean includeDrafts) {
        Election election = findAndSync(electionId);
        if (!includeDrafts && election.getStatus() == ElectionStatus.DRAFT) {
            throw new ResourceNotFoundException("Election not found.");
        }
        return toDto(election, true);
    }

    @Transactional
    public Election findAndSync(Long electionId) {
        Election election = electionRepository.findById(electionId)
                .orElseThrow(() -> new ResourceNotFoundException("Election not found with ID " + electionId));
        return syncStatusIfNeeded(election);
    }

    public Election syncStatusIfNeeded(Election election) {
        ElectionStatus current = election.getStatus();
        if (current == ElectionStatus.DRAFT || current == ElectionStatus.CANCELLED || current == ElectionStatus.COMPLETED) {
            return election;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        ElectionStatus target = current;
        if (now.isAfter(election.getEndDate())) {
            target = ElectionStatus.COMPLETED;
        } else if (!now.isBefore(election.getStartDate()) && current == ElectionStatus.UPCOMING) {
            target = ElectionStatus.ACTIVE;
        }
        if (target != current) {
            election.setStatus(target);
            return electionRepository.save(election);
        }
        return election;
    }

    private void validateDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        if (!endDate.isAfter(startDate)) {
            throw new BadRequestException("Election end date must be strictly after the start date.");
        }
    }

    private ElectionStatus resolveRequestedStatus(ElectionStatus requested, LocalDateTime startDate, LocalDateTime endDate) {
        if (requested == ElectionStatus.DRAFT || requested == ElectionStatus.CANCELLED || requested == ElectionStatus.COMPLETED) {
            return requested;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (now.isAfter(endDate)) {
            return ElectionStatus.COMPLETED;
        }
        return now.isBefore(startDate) ? ElectionStatus.UPCOMING : ElectionStatus.ACTIVE;
    }

    public ElectionDto toDto(Election election, boolean includeCandidates) {
        List<ElectionCandidate> assignments = electionCandidateRepository
                .findByElectionIdOrderByBallotNumberAsc(election.getId());
        long votesCast = voteRepository.countByElectionId(election.getId());

        List<ElectionCandidateDto> candidateDtos = includeCandidates
                ? assignments.stream().map(ec -> new ElectionCandidateDto(
                        ec.getId(),
                        ec.getCandidate().getId(),
                        ec.getCandidate().getFullName(),
                        ec.getCandidate().getPartyName(),
                        ec.getCandidate().getBiography(),
                        ec.getCandidate().getManifesto(),
                        ec.getCandidate().getPhotoUrl(),
                        ec.getBallotNumber(),
                        ec.getPositionTitle(),
                        ec.getStatus()
                )).toList()
                : List.of();

        long approvedCount = assignments.stream()
                .filter(ec -> ec.getStatus() == ElectionCandidateStatus.APPROVED)
                .count();

        return new ElectionDto(
                election.getId(),
                election.getTitle(),
                election.getDescription(),
                election.getElectionType(),
                election.getStartDate(),
                election.getEndDate(),
                election.getStatus(),
                election.isPublishResults(),
                election.getResultsPublishedAt(),
                approvedCount,
                votesCast,
                election.getCreatedAt(),
                election.getUpdatedAt(),
                candidateDtos
        );
    }
}
