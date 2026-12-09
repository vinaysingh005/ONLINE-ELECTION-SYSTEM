package com.election.system.service;

import com.election.system.dto.ElectionDtos.ElectionDto;
import com.election.system.dto.ResultDtos.CandidateResultDto;
import com.election.system.dto.ResultDtos.ElectionResultDto;
import com.election.system.entity.Candidate;
import com.election.system.entity.Voter;
import com.election.system.repository.CandidateRepository;
import com.election.system.repository.VoterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReportService {

    private final VoterRepository voterRepository;
    private final CandidateRepository candidateRepository;
    private final ElectionService electionService;
    private final ResultService resultService;

    public ReportService(
            VoterRepository voterRepository,
            CandidateRepository candidateRepository,
            ElectionService electionService,
            ResultService resultService
    ) {
        this.voterRepository = voterRepository;
        this.candidateRepository = candidateRepository;
        this.electionService = electionService;
        this.resultService = resultService;
    }

    @Transactional(readOnly = true)
    public String exportVotersCsv() {
        List<Voter> voters = voterRepository.findAll();
        StringBuilder sb = new StringBuilder();
        sb.append("Voter ID,Full Name,Email,Eligibility Status,Account Status,Registered At\n");
        for (Voter v : voters) {
            sb.append(csv(v.getVoterIdNumber())).append(',')
              .append(csv(v.getUser().getFullName())).append(',')
              .append(csv(v.getUser().getEmail())).append(',')
              .append(csv(v.getEligibilityStatus().name())).append(',')
              .append(csv(v.getUser().getStatus().name())).append(',')
              .append(csv(String.valueOf(v.getCreatedAt()))).append('\n');
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public String exportCandidatesCsv() {
        List<Candidate> candidates = candidateRepository.findAllByOrderByCreatedAtDesc();
        StringBuilder sb = new StringBuilder();
        sb.append("Candidate ID,Full Name,Party/Group,Status,Created At\n");
        for (Candidate c : candidates) {
            sb.append(c.getId()).append(',')
              .append(csv(c.getFullName())).append(',')
              .append(csv(c.getPartyName())).append(',')
              .append(csv(c.getStatus().name())).append(',')
              .append(csv(String.valueOf(c.getCreatedAt()))).append('\n');
        }
        return sb.toString();
    }

    @Transactional
    public String exportElectionsCsv() {
        List<ElectionDto> elections = electionService.listElections(true);
        StringBuilder sb = new StringBuilder();
        sb.append("Election ID,Title,Type,Status,Start Date,End Date,Candidates,Votes Cast,Results Published\n");
        for (ElectionDto e : elections) {
            sb.append(e.id()).append(',')
              .append(csv(e.title())).append(',')
              .append(csv(e.electionType())).append(',')
              .append(csv(e.status().name())).append(',')
              .append(csv(String.valueOf(e.startDate()))).append(',')
              .append(csv(String.valueOf(e.endDate()))).append(',')
              .append(e.candidateCount()).append(',')
              .append(e.totalVotesCast()).append(',')
              .append(e.publishResults()).append('\n');
        }
        return sb.toString();
    }

    @Transactional
    public String exportElectionResultCsv(Long electionId, boolean isAdmin) {
        ElectionResultDto result = resultService.getElectionResult(electionId, isAdmin);
        StringBuilder sb = new StringBuilder();
        sb.append("Election,Status,Total Votes,Eligible Voters,Turnout %\n");
        sb.append(csv(result.electionTitle())).append(',')
          .append(csv(result.status().name())).append(',')
          .append(result.totalVotes()).append(',')
          .append(result.eligibleVotersCount()).append(',')
          .append(result.turnoutPercentage()).append('\n').append('\n');

        sb.append("Ballot #,Candidate Name,Party/Group,Position,Votes,Percentage %,Winner\n");
        for (CandidateResultDto c : result.candidates()) {
            sb.append(c.ballotNumber()).append(',')
              .append(csv(c.fullName())).append(',')
              .append(csv(c.partyName())).append(',')
              .append(csv(c.positionTitle())).append(',')
              .append(c.voteCount()).append(',')
              .append(c.percentage()).append(',')
              .append(c.winner() ? "YES" : "NO").append('\n');
        }
        return sb.toString();
    }

    private String csv(String value) {
        if (value == null) {
            return "";
        }
        String sanitized = value;
        // Mitigate CSV formula injection in spreadsheet tools
        if (!sanitized.isEmpty() && "=+-@".indexOf(sanitized.charAt(0)) >= 0) {
            sanitized = "'" + sanitized;
        }
        return "\"" + sanitized.replace("\"", "\"\"") + "\"";
    }
}
