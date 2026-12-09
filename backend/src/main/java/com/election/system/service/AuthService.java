package com.election.system.service;

import com.election.system.dto.AuthDtos.*;
import com.election.system.entity.PasswordResetToken;
import com.election.system.entity.Role;
import com.election.system.entity.User;
import com.election.system.entity.Voter;
import com.election.system.entity.enums.AccountStatus;
import com.election.system.entity.enums.EligibilityStatus;
import com.election.system.entity.enums.NotificationType;
import com.election.system.entity.enums.RoleName;
import com.election.system.exception.BadRequestException;
import com.election.system.exception.ConflictException;
import com.election.system.exception.ForbiddenException;
import com.election.system.exception.ResourceNotFoundException;
import com.election.system.exception.UnauthorizedException;
import com.election.system.repository.PasswordResetTokenRepository;
import com.election.system.repository.RoleRepository;
import com.election.system.repository.UserRepository;
import com.election.system.repository.VoterRepository;
import com.election.system.security.CustomUserDetails;
import com.election.system.security.JwtTokenProvider;
import com.election.system.security.TokenBlacklistService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.time.Year;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final VoterRepository voterRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistService tokenBlacklistService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            VoterRepository voterRepository,
            PasswordResetTokenRepository resetTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            TokenBlacklistService tokenBlacklistService,
            AuditLogService auditLogService,
            NotificationService notificationService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.voterRepository = voterRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.tokenBlacklistService = tokenBlacklistService;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    @Transactional
    public UserSummaryDto registerVoter(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }

        int age = Period.between(request.dateOfBirth(), LocalDate.now()).getYears();
        if (age < 18) {
            throw new BadRequestException("Voters must be at least 18 years old to register.");
        }

        Role voterRole = roleRepository.findByName(RoleName.ROLE_VOTER)
                .orElseThrow(() -> new IllegalStateException("ROLE_VOTER is not initialized in the database."));

        User user = new User();
        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        // Account is active for login so the voter can inspect status, while voting requires VERIFIED eligibility
        user.setStatus(AccountStatus.ACTIVE);
        user.setRoles(Set.of(voterRole));
        user = userRepository.save(user);

        Voter voter = new Voter();
        voter.setUser(user);
        voter.setVoterIdNumber(generateUniqueVoterId());
        voter.setDateOfBirth(request.dateOfBirth());
        voter.setNationalIdLast4(request.nationalIdLast4());
        voter.setPhone(request.phone() != null ? request.phone().trim() : null);
        voter.setAddress(request.address() != null ? request.address().trim() : null);
        voter.setEligibilityStatus(EligibilityStatus.PENDING);
        voter = voterRepository.save(voter);

        auditLogService.log(user, "VOTER_REGISTERED", "VOTER", String.valueOf(voter.getId()),
                "Registered voter with ID " + voter.getVoterIdNumber() + " (Pending verification)");

        notificationService.notifyUser(
                user,
                "Registration Received",
                "Welcome to the Online Election System. Your Voter ID is " + voter.getVoterIdNumber()
                        + ". An administrator will verify your eligibility before you can cast a ballot.",
                NotificationType.INFO
        );

        return toUserSummary(user, voter);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            auditLogService.log(user, "LOGIN_FAILED", "USER", String.valueOf(user.getId()),
                    "Invalid password attempt");
            throw new UnauthorizedException("Invalid email or password.");
        }

        if (user.getStatus() == AccountStatus.SUSPENDED) {
            throw new ForbiddenException("Your account has been suspended. Please contact an election administrator.");
        }
        if (user.getStatus() == AccountStatus.REJECTED) {
            throw new ForbiddenException("Your registration has been rejected.");
        }
        if (user.getStatus() == AccountStatus.PENDING) {
            throw new ForbiddenException("Your account is still pending activation.");
        }

        CustomUserDetails details = new CustomUserDetails(user);
        String token = jwtTokenProvider.generateToken(details);
        Voter voter = voterRepository.findByUserId(user.getId()).orElse(null);

        auditLogService.log(user, "USER_LOGIN", "USER", String.valueOf(user.getId()),
                "Successful authentication");

        return new AuthResponse(token, "Bearer", jwtTokenProvider.getExpirationMs(), toUserSummary(user, voter));
    }

    @Transactional
    public void logout(String bearerToken, Long userId) {
        if (bearerToken != null && jwtTokenProvider.validateToken(bearerToken)) {
            tokenBlacklistService.revoke(
                    jwtTokenProvider.getJti(bearerToken),
                    jwtTokenProvider.getExpiration(bearerToken)
            );
        }
        if (userId != null) {
            userRepository.findById(userId).ifPresent(user ->
                    auditLogService.log(user, "USER_LOGOUT", "USER", String.valueOf(user.getId()),
                            "User signed out and token revoked"));
        }
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Voter voter = voterRepository.findByUserId(user.getId()).orElse(null);
        return toUserSummary(user, voter);
    }

    @Transactional
    public ForgotPasswordResponse initiatePasswordReset(ForgotPasswordRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim()).orElse(null);
        if (user == null) {
            return new ForgotPasswordResponse(
                    "If an account exists for that email, password reset instructions have been generated.",
                    null
            );
        }

        String rawToken = UUID.randomUUID().toString().replace("-", "");
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(sha256(rawToken));
        resetToken.setExpiresAt(Instant.now().plusSeconds(1800)); // 30 minutes
        resetToken.setUsed(false);
        resetTokenRepository.save(resetToken);

        auditLogService.log(user, "PASSWORD_RESET_REQUESTED", "USER", String.valueOf(user.getId()),
                "Password reset token issued (academic demo workflow)");

        // Note: In production, this token would be sent over an authenticated email service, never returned in JSON.
        return new ForgotPasswordResponse(
                "Password reset token generated for local academic demo. Use it within 30 minutes.",
                rawToken
        );
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String hash = sha256(request.token().trim());
        PasswordResetToken resetToken = resetTokenRepository.findByTokenHashAndUsedFalse(hash)
                .orElseThrow(() -> new BadRequestException("Invalid or already used reset token."));

        if (resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Password reset token has expired.");
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        resetToken.setUsed(true);
        resetTokenRepository.save(resetToken);

        auditLogService.log(user, "PASSWORD_RESET_COMPLETED", "USER", String.valueOf(user.getId()),
                "Password reset completed");
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        auditLogService.log(user, "PASSWORD_CHANGED", "USER", String.valueOf(user.getId()),
                "User changed account password");
    }

    public UserSummaryDto toUserSummary(User user, Voter voter) {
        List<String> roles = user.getRoles().stream()
                .map(r -> r.getName().name())
                .sorted()
                .toList();
        return new UserSummaryDto(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getStatus(),
                roles,
                voter != null ? voter.getVoterIdNumber() : null,
                voter != null ? voter.getEligibilityStatus() : null
        );
    }

    private String generateUniqueVoterId() {
        int year = Year.now().getValue();
        for (int i = 0; i < 10; i++) {
            int num = 100000 + SECURE_RANDOM.nextInt(900000);
            String candidateId = "VTR-" + year + "-" + num;
            if (!voterRepository.existsByVoterIdNumber(candidateId)) {
                return candidateId;
            }
        }
        return "VTR-" + year + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    public static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
