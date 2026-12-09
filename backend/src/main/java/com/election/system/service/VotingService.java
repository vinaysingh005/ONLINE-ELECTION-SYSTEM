package com.election.system.service;

import com.election.system.dto.VoteDtos.*;
import com.election.system.entity.*;
import com.election.system.entity.enums.*;
import com.election.system.exception.BadRequestException;
import com.election.system.exception.ConflictException;
import com.election.system.exception.ForbiddenException;
import com.election.system.exception.ResourceNotFoundException;
import com.election.system.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class VotingService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String RECEIPT_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final VoterRepository voterRepository;
    private final ElectionRepository electionRepository;
    private final ElectionCandidateRepository electionCandidateRepository;
    private final VoterElectionStatusRepository statusRepository;
    private final VoteRepository voteRepository;
    private final ElectionService electionService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final Clock clock;

    public VotingService(
            VoterRepository voterRepository,
            ElectionRepository electionRepository,
            ElectionCandidateRepository electionCandidateRepository,
            VoterElectionStatusRepository statusRepository,
            VoteRepository voteRepository,
            ElectionService electionService,
            AuditLogService auditLogService,
            NotificationService notificationService,
            Clock clock
    ) {
        this.voterRepository = voterRepository;
        this.electionRepository = electionRepository;
        this.electionCandidateRepository = electionCandidateRepository;
        this.statusRepository = statusRepository;
        this.voteRepository = voteRepository;
        this.electionService = electionService;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    @Transactional
    public List<VoterElectionEligibilityDto> getEligibleElections(Long userId) {
        Voter voter = voterRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Voter profile not found for current user."));

        boolean voterVerified = voter.getEligibilityStatus() == EligibilityStatus.VERIFIED
                && voter.getUser().getStatus() == AccountStatus.ACTIVE;

        List<Election> visibleElections = electionRepository.findByStatusInOrderByStartDateAsc(
                List.of(ElectionStatus.ACTIVE, ElectionStatus.UPCOMING, ElectionStatus.COMPLETED)
        );

        LocalDateTime now = LocalDateTime.now(clock);

        return visibleElections.stream()
                .map(electionService::syncStatusIfNeeded)
                .map(election -> {
                    Optional<VoterElectionStatus> vesOpt = statusRepository
                            .findByVoterIdAndElectionId(voter.getId(), election.getId());
                    boolean eligibleForElection = vesOpt.map(VoterElectionStatus::isEligible).orElse(true);
                    boolean hasVoted = vesOpt.map(VoterElectionStatus::isHasVoted).orElse(false);
                    Instant votedAt = vesOpt.map(VoterElectionStatus::getVotedAt).orElse(null);
                    String receiptCode = vesOpt.map(VoterElectionStatus::getReceiptCode).orElse(null);

                    boolean withinWindow = election.getStatus() == ElectionStatus.ACTIVE
                            && !now.isBefore(election.getStartDate())
                            && !now.isAfter(election.getEndDate());

                    long candidateCount = electionCandidateRepository.countByElectionIdAndStatus(
                            election.getId(), ElectionCandidateStatus.APPROVED);

                    return new VoterElectionEligibilityDto(
                            election.getId(),
                            election.getTitle(),
                            election.getDescription(),
                            election.getElectionType(),
                            election.getStartDate(),
                            election.getEndDate(),
                            election.getStatus(),
                            voterVerified,
                            voterVerified && eligibleForElection,
                            withinWindow,
                            hasVoted,
                            votedAt,
                            receiptCode,
                            candidateCount
                    );
                })
                .toList();
    }

    @Transactional
    public VoteReceiptDto castVote(Long userId, CastVoteRequest request) {
        Voter voter = voterRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Voter profile not found."));
        User user = voter.getUser();

        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new ForbiddenException("Your account is not active.");
        }
        if (voter.getEligibilityStatus() != EligibilityStatus.VERIFIED) {
            throw new ForbiddenException("Your voter eligibility must be verified by an administrator before voting.");
        }

        Election election = electionService.findAndSync(request.electionId());
        LocalDateTime now = LocalDateTime.now(clock);

        if (election.getStatus() != ElectionStatus.ACTIVE) {
            throw new BadRequestException("Voting is not open because this election is " + election.getStatus() + ".");
        }
        if (now.isBefore(election.getStartDate()) || now.isAfter(election.getEndDate())) {
            throw new BadRequestException("Voting is outside the scheduled election time window.");
        }

        ElectionCandidate assignment = electionCandidateRepository
                .findByElectionIdAndCandidateId(election.getId(), request.candidateId())
                .orElseThrow(() -> new BadRequestException("Selected candidate is not registered in this election."));

        if (assignment.getStatus() != ElectionCandidateStatus.APPROVED
                || assignment.getCandidate().getStatus() != CandidateStatus.ACTIVE) {
            throw new BadRequestException("Selected candidate is not eligible to receive votes in this election.");
        }

        VoterElectionStatus participation = statusRepository
                .findForUpdateByVoterIdAndElectionId(voter.getId(), election.getId())
                .orElseGet(() -> {
                    VoterElectionStatus created = new VoterElectionStatus();
                    created.setVoter(voter);
                    created.setElection(election);
                    created.setEligible(true);
                    created.setHasVoted(false);
                    return created;
                });

        if (!participation.isEligible()) {
            throw new ForbiddenException("You are marked ineligible for this specific election.");
        }
        if (participation.isHasVoted()) {
            throw new ConflictException("Duplicate vote prevented: you have already voted in this election.");
        }

        Instant castInstant = Instant.now(clock);
        String receiptCode = generateReceiptCode();

        participation.setHasVoted(true);
        participation.setVotedAt(castInstant);
        participation.setReceiptCode(receiptCode);
        statusRepository.save(participation);

        // Decoupled anonymous ballot record: stores NO voter_id or user_id
        Vote ballot = new Vote();
        ballot.setElection(election);
        ballot.setCandidate(assignment.getCandidate());
        ballot.setBallotTokenHash(AuthService.sha256(UUID.randomUUID() + ":" + SECURE_RANDOM.nextLong()));
        ballot.setCastAt(castInstant);
        voteRepository.save(ballot);

        // Audit log intentionally omits candidate choice and receipt code
        auditLogService.log(user, "VOTE_PARTICIPATION_RECORDED", "ELECTION", String.valueOf(election.getId()),
                "Verified voter " + voter.getVoterIdNumber() + " recorded participation in election #" + election.getId());

        notificationService.notifyUser(
                user,
                "Vote Confirmation",
                "Your participation in '" + election.getTitle() + "' was recorded. Receipt: " + receiptCode
                        + ". Your ballot choice is stored separately from your identity.",
                NotificationType.SUCCESS
        );

        return new VoteReceiptDto(
                election.getId(),
                election.getTitle(),
                receiptCode,
                castInstant,
                "Academic simulation notice: Your participation status and ballot choice are stored in decoupled tables; candidate selection is never exposed to administrators."
        );
    }

    @Transactional(readOnly = true)
    public List<VoteParticipationStatusDto> getVoterParticipationStatus(Long userId) {
        Voter voter = voterRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Voter profile not found."));

        return statusRepository.findByVoterIdOrderByUpdatedAtDesc(voter.getId())
                .stream()
                .map(ves -> new VoteParticipationStatusDto(
                        ves.getElection().getId(),
                        ves.getElection().getTitle(),
                        electionService.syncStatusIfNeeded(ves.getElection()).getStatus(),
                        ves.isHasVoted(),
                        ves.getVotedAt(),
                        ves.getReceiptCode()
                ))
                .toList();
    }

    private String generateReceiptCode() {
        StringBuilder sb = new StringBuilder("RCPT-");
        for (int i = 0; i < 10; i++) {
            sb.append(RECEIPT_CHARS.charAt(SECURE_RANDOM.nextInt(RECEIPT_CHARS.length())));
        }
        return sb.toString();
    }
}
