package com.c2c.placeme.dto;

import com.c2c.placeme.model.Application;
import com.c2c.placeme.model.Job;
import com.c2c.placeme.model.User;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public class Dtos {

    public record SignupRequest(
            @NotBlank @Size(max = 120) String fullName,
            @Email @NotBlank String email,
            @NotBlank @Size(min = 6, max = 100, message = "Password must be at least 6 characters") String password,
            User.Role role) {}

    public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}

    public record AuthResponse(String token, String fullName, User.Role role) {}

    public record JobRequest(
            @NotBlank String title,
            @NotBlank String company,
            @Size(max = 2000) String description,
            String skills,
            @DecimalMin("0.0") @DecimalMax("10.0") Double minCgpa,
            @Min(0) Integer ctcLakhs) {}

    public record ApplyRequest(@NotNull(message = "jobId is required") Long jobId) {}

    public record StudentSummary(Long id, String fullName, String email, User.Role role) {
        public static StudentSummary from(User u) {
            return new StudentSummary(u.getId(), u.getFullName(), u.getEmail(), u.getRole());
        }
    }

    public record JobSummary(Long id, String title, String company) {
        public static JobSummary from(Job j) {
            return new JobSummary(j.getId(), j.getTitle(), j.getCompany());
        }
    }

    public record ApplicationDto(
            Long id,
            StudentSummary student,
            JobSummary job,
            Application.Status status,
            Instant appliedAt) {
        public static ApplicationDto from(Application a) {
            return new ApplicationDto(
                    a.getId(),
                    StudentSummary.from(a.getStudent()),
                    JobSummary.from(a.getJob()),
                    a.getStatus(),
                    a.getAppliedAt());
        }
    }
}
