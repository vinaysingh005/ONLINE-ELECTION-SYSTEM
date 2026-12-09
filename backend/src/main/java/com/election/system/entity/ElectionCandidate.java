package com.election.system.entity;

import com.election.system.entity.enums.ElectionCandidateStatus;
import jakarta.persistence.*;

@Entity
@Table(name = "election_candidates",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_election_candidate", columnNames = {"election_id", "candidate_id"}),
                @UniqueConstraint(name = "uq_election_ballot_number", columnNames = {"election_id", "ballot_number"})
        },
        indexes = {
                @Index(name = "idx_ec_election_status", columnList = "election_id, status")
        })
public class ElectionCandidate extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "election_id", nullable = false)
    private Election election;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @Column(name = "ballot_number", nullable = false)
    private Integer ballotNumber;

    @Column(name = "position_title", nullable = false, length = 120)
    private String positionTitle = "Representative";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ElectionCandidateStatus status = ElectionCandidateStatus.APPROVED;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Election getElection() {
        return election;
    }

    public void setElection(Election election) {
        this.election = election;
    }

    public Candidate getCandidate() {
        return candidate;
    }

    public void setCandidate(Candidate candidate) {
        this.candidate = candidate;
    }

    public Integer getBallotNumber() {
        return ballotNumber;
    }

    public void setBallotNumber(Integer ballotNumber) {
        this.ballotNumber = ballotNumber;
    }

    public String getPositionTitle() {
        return positionTitle;
    }

    public void setPositionTitle(String positionTitle) {
        this.positionTitle = positionTitle;
    }

    public ElectionCandidateStatus getStatus() {
        return status;
    }

    public void setStatus(ElectionCandidateStatus status) {
        this.status = status;
    }
}
