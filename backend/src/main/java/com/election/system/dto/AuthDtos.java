package com.election.system.dto;

import com.election.system.entity.enums.AccountStatus;
import com.election.system.entity.enums.EligibilityStatus;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public class AuthDtos {

    public record RegisterRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Please enter a valid email address")
            @Size(max = 150)
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
            @Pattern(
                    regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$",
                    message = "Password must include uppercase, lowercase, and a number"
            )
            String password,

            @NotNull(message = "Date of birth is required")
            @Past(message = "Date of birth must be in the past")
            LocalDate dateOfBirth,

            @NotBlank(message = "Last 4 digits of National ID are required")
            @Pattern(regexp = "^\\d{4}$", message = "National ID last 4 must be exactly 4 digits")
            String nationalIdLast4,

            @Size(max = 25)
            String phone,

            @Size(max = 255)
            String address
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            String email,

            @NotBlank(message = "Password is required")
            String password
    ) {}

    public record UserSummaryDto(
            Long id,
            String email,
            String fullName,
            AccountStatus status,
            List<String> roles,
            String voterIdNumber,
            EligibilityStatus eligibilityStatus
    ) {}

    public record AuthResponse(
            String accessToken,
            String tokenType,
            long expiresInMs,
            UserSummaryDto user
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            String email
    ) {}

    public record ForgotPasswordResponse(
            String message,
            String simulatedResetToken
    ) {}

    public record ResetPasswordRequest(
            @NotBlank(message = "Reset token is required")
            String token,

            @NotBlank(message = "New password is required")
            @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
            @Pattern(
                    regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$",
                    message = "Password must include uppercase, lowercase, and a number"
            )
            String newPassword
    ) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required")
            String currentPassword,

            @NotBlank(message = "New password is required")
            @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
            @Pattern(
                    regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$",
                    message = "Password must include uppercase, lowercase, and a number"
            )
            String newPassword
    ) {}
}
