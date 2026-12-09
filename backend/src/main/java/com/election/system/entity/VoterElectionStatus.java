package com.election.system.entity;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Tracks whether an eligible voter has participated in an election.
 * Intentionally stores NO candidate choice or ballot reference.
 */
@Entity
@Table(name = "voter_election_status",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_voter_election", columnNames = {"voter_id", "election_id"})
        },
        indexes = {
                @Index(name = "idx_ves_election_voted", columnList = "election_id, has_voted")
        })
public class VoterElectionStatus extends BaseTimestampEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "voter_id", nullable = false)
    private Voter voter;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "election_id", nullable = false)
    private Election election;

    @Column(nullable = false)
    private boolean eligible = true;

    @Column(name = "has_voted", nullable = false)
    private boolean hasVoted = false;

    @Column(name = "voted_at")
    private Instant votedAt;

    @Column(name = "receipt_code", unique = true, length = 64)
    private String receiptCode;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Voter getVoter() {
        return voter;
    }

    public void setVoter(Voter voter) {
        this.voter = voter;
    }

    public Election getElection() {
        return election;
    }

    public void setElection(Election election) {
        this.election = election;
    }

    public boolean isEligible() {
        return eligible;
    }

    public void setEligible(boolean eligible) {
        this.eligible = eligible;
    }

    public boolean isHasVoted() {
        return hasVoted;
    }

    public void setHasVoted(boolean hasVoted) {
        this.hasVoted = hasVoted;
    }

    public Instant getVotedAt() {
        return votedAt;
    }

    public void setVotedAt(Instant votedAt) {
        this.votedAt = votedAt;
    }

    public String getReceiptCode() {
        return receiptCode;
    }

    public void setReceiptCode(String receiptCode) {
        this.receiptCode = receiptCode;
    }
}
