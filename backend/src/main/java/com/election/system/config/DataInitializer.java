package com.election.system.config;

import com.election.system.entity.*;
import com.election.system.entity.enums.*;
import com.election.system.repository.*;
import com.election.system.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final VoterRepository voterRepository;
    private final CandidateRepository candidateRepository;
    private final ElectionRepository electionRepository;
    private final ElectionCandidateRepository electionCandidateRepository;
    private final VoterElectionStatusRepository voterElectionStatusRepository;
    private final VoteRepository voteRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    private final boolean seedEnabled;
    private final String demoAdminEmail;
    private final String demoAdminPassword;
    private final String demoVoterPassword;

    public DataInitializer(
            RoleRepository roleRepository,
            UserRepository userRepository,
            VoterRepository voterRepository,
            CandidateRepository candidateRepository,
            ElectionRepository electionRepository,
            ElectionCandidateRepository electionCandidateRepository,
            VoterElectionStatusRepository voterElectionStatusRepository,
            VoteRepository voteRepository,
            NotificationRepository notificationRepository,
            AuditLogRepository auditLogRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.demo.seed-enabled:true}") boolean seedEnabled,
            @Value("${app.demo.admin-email:admin@election.local}") String demoAdminEmail,
            @Value("${app.demo.admin-password:DemoAdmin!2026}") String demoAdminPassword,
            @Value("${app.demo.voter-password:DemoVoter!2026}") String demoVoterPassword
    ) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.voterRepository = voterRepository;
        this.candidateRepository = candidateRepository;
        this.electionRepository = electionRepository;
        this.electionCandidateRepository = electionCandidateRepository;
        this.voterElectionStatusRepository = voterElectionStatusRepository;
        this.voteRepository = voteRepository;
        this.notificationRepository = notificationRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedEnabled = seedEnabled;
        this.demoAdminEmail = demoAdminEmail;
        this.demoAdminPassword = demoAdminPassword;
        this.demoVoterPassword = demoVoterPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_ADMIN, "Election administrator")));
        Role voterRole = roleRepository.findByName(RoleName.ROLE_VOTER)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_VOTER, "Registered voter")));

        if (!seedEnabled || userRepository.count() > 0) {
            return;
        }

        log.info("Seeding demonstration data for Online Election System...");

        User admin = new User();
        admin.setEmail(demoAdminEmail);
        admin.setFullName("Dr. Elena Vance (Chief Electoral Officer)");
        admin.setPasswordHash(passwordEncoder.encode(demoAdminPassword));
        admin.setStatus(AccountStatus.ACTIVE);
        admin.setRoles(Set.of(adminRole));
        admin = userRepository.save(admin);

        Voter alice = createVoter("alice.voter@election.local", "Alice Mercer", "VTR-2026-100101",
                LocalDate.of(1998, 5, 14), "4821", EligibilityStatus.VERIFIED, admin, voterRole);
        Voter marcus = createVoter("marcus.chen@election.local", "Marcus Chen", "VTR-2026-100102",
                LocalDate.of(1996, 9, 22), "7390", EligibilityStatus.VERIFIED, admin, voterRole);
        Voter priya = createVoter("priya.nair@election.local", "Priya Nair", "VTR-2026-100103",
                LocalDate.of(1999, 1, 8), "1156", EligibilityStatus.VERIFIED, admin, voterRole);
        Voter david = createVoter("david.okafor@election.local", "David Okafor", "VTR-2026-100104",
                LocalDate.of(1995, 11, 30), "9024", EligibilityStatus.VERIFIED, admin, voterRole);
        createVoter("sofia.pending@election.local", "Sofia Alvarez", "VTR-2026-100105",
                LocalDate.of(2001, 3, 19), "6632", EligibilityStatus.PENDING, null, voterRole);

        Candidate c1 = createCandidate("Claire Sterling", "Unity Civic Alliance",
                "Former Student Senate Treasurer with 4 years of campus governance experience.",
                "Transparent student budget portals, expanded 24/7 library access, and digital civic participation.");
        Candidate c2 = createCandidate("Liam Thorne", "Future Forward Coalition",
                "Computer Science graduate lead focused on campus infrastructure and green transit.",
                "Solar micro-grid expansion, modernized lab equipment grants, and tuition fee transparency.");
        Candidate c3 = createCandidate("Nadia Al-Mansoor", "Academic Reform Party",
                "Policy researcher advocating for mental health resources and research fellowships.",
                "Doubling undergraduate research stipends and universal campus wellness counseling.");
        Candidate c4 = createCandidate("Dr. Julian Brooks", "Open Science Caucus",
                "Professor of Information Systems and open-source infrastructure advocate.",
                "Open-access academic publishing and zero-cost textbook initiatives.");
        Candidate c5 = createCandidate("Dr. Mei-Ling Zhou", "Digital Infrastructure Group",
                "Chair of Distributed Systems Lab leading campus cloud modernization.",
                "High-availability campus research clusters and cybersecurity literacy programs.");
        Candidate c6 = createCandidate("Hannah Lindqvist", "Green Campus Initiative",
                "Environmental engineering lead coordinating zero-waste campus operations.",
                "100% compostable dining services and expanded bike-share networks.");

        LocalDateTime now = LocalDateTime.now();

        // 1. Active Election (Alice has NOT voted yet so demo login can immediately test voting)
        Election activeElection = new Election();
        activeElection.setTitle("2026 University Student Council Presidential Election");
        activeElection.setDescription("Annual campus-wide election for the Student Council President and Executive Board. All verified voters may cast one confidential ballot.");
        activeElection.setElectionType("GENERAL");
        activeElection.setStartDate(now.minusDays(1));
        activeElection.setEndDate(now.plusDays(7));
        activeElection.setStatus(ElectionStatus.ACTIVE);
        activeElection.setPublishResults(false);
        activeElection.setCreatedBy(admin);
        activeElection = electionRepository.save(activeElection);

        assign(activeElection, c1, 1, "Student Council President");
        assign(activeElection, c2, 2, "Student Council President");
        assign(activeElection, c3, 3, "Student Council President");

        recordDemoVote(marcus, activeElection, c1, "RCPT-DEMO-ACT01", Instant.now().minusSeconds(7200));
        recordDemoVote(priya, activeElection, c2, "RCPT-DEMO-ACT02", Instant.now().minusSeconds(3600));

        // 2. Completed Election with Published Results
        Election completedElection = new Election();
        completedElection.setTitle("2026 Faculty Senate Technology Committee");
        completedElection.setDescription("Selection of the Faculty Senate Technology Chair overseeing institutional research computing and digital security standards.");
        completedElection.setElectionType("COMMITTEE");
        completedElection.setStartDate(now.minusDays(14));
        completedElection.setEndDate(now.minusDays(2));
        completedElection.setStatus(ElectionStatus.COMPLETED);
        completedElection.setPublishResults(true);
        completedElection.setResultsPublishedAt(Instant.now().minusSeconds(86400));
        completedElection.setCreatedBy(admin);
        completedElection = electionRepository.save(completedElection);

        assign(completedElection, c4, 1, "Technology Committee Chair");
        assign(completedElection, c5, 2, "Technology Committee Chair");
        assign(completedElection, c6, 3, "Technology Committee Chair");

        recordDemoVote(alice, completedElection, c5, "RCPT-DEMO-CMP01", Instant.now().minusSeconds(259200));
        recordDemoVote(marcus, completedElection, c5, "RCPT-DEMO-CMP02", Instant.now().minusSeconds(250000));
        recordDemoVote(priya, completedElection, c4, "RCPT-DEMO-CMP03", Instant.now().minusSeconds(240000));
        recordDemoVote(david, completedElection, c6, "RCPT-DEMO-CMP04", Instant.now().minusSeconds(230000));

        // 3. Upcoming Election
        Election upcomingElection = new Election();
        upcomingElection.setTitle("2026 Sustainability & Campus Green Board Referendum");
        upcomingElection.setDescription("Vote on representatives for the Campus Sustainability Board guiding the 2027 carbon-neutrality roadmap.");
        upcomingElection.setElectionType("REFERENDUM");
        upcomingElection.setStartDate(now.plusDays(3));
        upcomingElection.setEndDate(now.plusDays(10));
        upcomingElection.setStatus(ElectionStatus.UPCOMING);
        upcomingElection.setPublishResults(false);
        upcomingElection.setCreatedBy(admin);
        upcomingElection = electionRepository.save(upcomingElection);

        assign(upcomingElection, c6, 1, "Sustainability Director");
        assign(upcomingElection, c2, 2, "Sustainability Director");

        // 4. Draft Election
        Election draftElection = new Election();
        draftElection.setTitle("2027 Annual Budget Advisory Council");
        draftElection.setDescription("Draft election awaiting final candidate confirmation before publication.");
        draftElection.setElectionType("COUNCIL");
        draftElection.setStartDate(now.plusDays(15));
        draftElection.setEndDate(now.plusDays(25));
        draftElection.setStatus(ElectionStatus.DRAFT);
        draftElection.setPublishResults(false);
        draftElection.setCreatedBy(admin);
        electionRepository.save(draftElection);

        Notification welcome = new Notification();
        welcome.setUser(alice.getUser());
        welcome.setTitle("2026 Student Council Election Is Live");
        welcome.setMessage("Your voter eligibility is verified. Cast your confidential ballot before the voting window closes.");
        welcome.setType(NotificationType.ELECTION);
        notificationRepository.save(welcome);

        AuditLog seedAudit = new AuditLog();
        seedAudit.setActorUser(admin);
        seedAudit.setActorEmail(admin.getEmail());
        seedAudit.setActorRole("ROLE_ADMIN");
        seedAudit.setAction("DEMO_DATA_INITIALIZED");
        seedAudit.setEntityType("SYSTEM");
        seedAudit.setDetails("Initialized academic demonstration elections, candidates, and sample voters.");
        seedAudit.setIpAddress("127.0.0.1");
        auditLogRepository.save(seedAudit);
    }

    private Voter createVoter(
            String email,
            String fullName,
            String voterIdNumber,
            LocalDate dob,
            String last4,
            EligibilityStatus eligibility,
            User verifiedBy,
            Role voterRole
    ) {
        User user = new User();
        user.setEmail(email);
        user.setFullName(fullName);
        user.setPasswordHash(passwordEncoder.encode(demoVoterPassword));
        user.setStatus(AccountStatus.ACTIVE);
        user.setRoles(Set.of(voterRole));
        user = userRepository.save(user);

        Voter voter = new Voter();
        voter.setUser(user);
        voter.setVoterIdNumber(voterIdNumber);
        voter.setDateOfBirth(dob);
        voter.setNationalIdLast4(last4);
        voter.setPhone("+1-555-0100");
        voter.setAddress("University Campus District");
        voter.setEligibilityStatus(eligibility);
        if (verifiedBy != null) {
            voter.setVerifiedBy(verifiedBy);
            voter.setVerifiedAt(Instant.now());
        }
        return voterRepository.save(voter);
    }

    private Candidate createCandidate(String name, String party, String bio, String manifesto) {
        Candidate c = new Candidate();
        c.setFullName(name);
        c.setPartyName(party);
        c.setBiography(bio);
        c.setManifesto(manifesto);
        c.setStatus(CandidateStatus.ACTIVE);
        return candidateRepository.save(c);
    }

    private void assign(Election election, Candidate candidate, int ballotNumber, String position) {
        ElectionCandidate ec = new ElectionCandidate();
        ec.setElection(election);
        ec.setCandidate(candidate);
        ec.setBallotNumber(ballotNumber);
        ec.setPositionTitle(position);
        ec.setStatus(ElectionCandidateStatus.APPROVED);
        electionCandidateRepository.save(ec);
    }

    private void recordDemoVote(Voter voter, Election election, Candidate candidate, String receiptCode, Instant when) {
        VoterElectionStatus status = new VoterElectionStatus();
        status.setVoter(voter);
        status.setElection(election);
        status.setEligible(true);
        status.setHasVoted(true);
        status.setVotedAt(when);
        status.setReceiptCode(receiptCode);
        voterElectionStatusRepository.save(status);

        Vote vote = new Vote();
        vote.setElection(election);
        vote.setCandidate(candidate);
        vote.setBallotTokenHash(AuthService.sha256(UUID.randomUUID().toString()));
        vote.setCastAt(when);
        voteRepository.save(vote);
    }
}
