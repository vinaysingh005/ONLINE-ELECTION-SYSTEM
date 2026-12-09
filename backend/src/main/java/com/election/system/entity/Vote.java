package com.election.system.entity;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Decoupled ballot choice entity.
 * SECURITY DESIGN: No voter_id or user_id column exists here so administrators
 * querying votes cannot directly map a ballot choice back to a voter identity.
 * (Academic demo limitation: timestamp correlation is still theoretically possible
 * in low-traffic tests without cryptographic mix-nets.)
 */
@Entity
@Table(name = "votes", indexes = {
        @Index(name = "idx_votes_election_candidate", columnList = "election_id, candidate_id"),
        @Index(name = "idx_votes_cast_at", columnList = "cast_at")
})
public class Vote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "election_id", nullable = false)
    private Election election;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_id", nullable = false)
    private Candidate candidate;

    @Column(name = "ballot_token_hash", nullable = false, unique = true, length = 64)
    private String ballotTokenHash;

    @Column(name = "cast_at", nullable = false)
    private Instant castAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (this.castAt == null) {
            this.castAt = now;
        }
        if (this.createdAt == null) {
            this.createdAt = now;
        }
    }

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

    public String getBallotTokenHash() {
        return ballotTokenHash;
    }

    public void setBallotTokenHash(String ballotTokenHash) {
        this.ballotTokenHash = ballotTokenHash;
    }

    public Instant getCastAt() {
        return castAt;
    }

    public void setCastAt(Instant castAt) {
        this.castAt = castAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
