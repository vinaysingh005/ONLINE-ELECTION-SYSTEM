package com.election.system.service;

import com.election.system.dto.AuthDtos.*;
import com.election.system.entity.Role;
import com.election.system.entity.User;
import com.election.system.entity.Voter;
import com.election.system.entity.enums.AccountStatus;
import com.election.system.entity.enums.EligibilityStatus;
import com.election.system.entity.enums.RoleName;
import com.election.system.exception.BadRequestException;
import com.election.system.exception.ConflictException;
import com.election.system.exception.ForbiddenException;
import com.election.system.exception.UnauthorizedException;
import com.election.system.repository.PasswordResetTokenRepository;
import com.election.system.repository.RoleRepository;
import com.election.system.repository.UserRepository;
import com.election.system.repository.VoterRepository;
import com.election.system.security.JwtTokenProvider;
import com.election.system.security.TokenBlacklistService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private VoterRepository voterRepository;
    @Mock private PasswordResetTokenRepository resetTokenRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private TokenBlacklistService tokenBlacklistService;
    @Mock private AuditLogService auditLogService;
    @Mock private NotificationService notificationService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepository, roleRepository, voterRepository, resetTokenRepository,
                passwordEncoder, jwtTokenProvider, tokenBlacklistService,
                auditLogService, notificationService
        );
    }

    @Test
    void registerVoter_succeedsWithValidAdult() {
        RegisterRequest req = new RegisterRequest(
                "Jane Doe", "jane@example.com", "StrongPass1",
                LocalDate.of(1999, 4, 10), "1234", "555-0199", "100 Civic Way"
        );

        Role voterRole = new Role(RoleName.ROLE_VOTER, "Voter");
        when(userRepository.existsByEmailIgnoreCase("jane@example.com")).thenReturn(false);
        when(roleRepository.findByName(RoleName.ROLE_VOTER)).thenReturn(Optional.of(voterRole));
        when(passwordEncoder.encode("StrongPass1")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });
        when(voterRepository.existsByVoterIdNumber(anyString())).thenReturn(false);
        when(voterRepository.save(any(Voter.class))).thenAnswer(inv -> {
            Voter v = inv.getArgument(0);
            v.setId(20L);
            return v;
        });

        UserSummaryDto res = authService.registerVoter(req);

        assertEquals("jane@example.com", res.email());
        assertEquals(EligibilityStatus.PENDING, res.eligibilityStatus());
        assertTrue(res.voterIdNumber().startsWith("VTR-"));
        verify(notificationService).notifyUser(any(User.class), anyString(), anyString(), any());
    }

    @Test
    void registerVoter_rejectsUnderageUser() {
        RegisterRequest req = new RegisterRequest(
                "Young User", "young@example.com", "StrongPass1",
                LocalDate.now().minusYears(16), "1234", null, null
        );
        when(userRepository.existsByEmailIgnoreCase("young@example.com")).thenReturn(false);

        assertThrows(BadRequestException.class, () -> authService.registerVoter(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerVoter_rejectsDuplicateEmail() {
        RegisterRequest req = new RegisterRequest(
                "Jane Doe", "dup@example.com", "StrongPass1",
                LocalDate.of(1995, 1, 1), "1234", null, null
        );
        when(userRepository.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.registerVoter(req));
    }

    @Test
    void login_rejectsInvalidPassword() {
        User user = new User();
        user.setId(1L);
        user.setEmail("user@example.com");
        user.setPasswordHash("encoded");
        user.setStatus(AccountStatus.ACTIVE);

        when(userRepository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPass", "encoded")).thenReturn(false);

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("user@example.com", "WrongPass")));
    }

    @Test
    void login_rejectsSuspendedAccount() {
        User user = new User();
        user.setId(1L);
        user.setEmail("suspended@example.com");
        user.setPasswordHash("encoded");
        user.setStatus(AccountStatus.SUSPENDED);
        user.setRoles(Set.of(new Role(RoleName.ROLE_VOTER, "Voter")));

        when(userRepository.findByEmailIgnoreCase("suspended@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("ValidPass1", "encoded")).thenReturn(true);

        assertThrows(ForbiddenException.class,
                () -> authService.login(new LoginRequest("suspended@example.com", "ValidPass1")));
    }
}
