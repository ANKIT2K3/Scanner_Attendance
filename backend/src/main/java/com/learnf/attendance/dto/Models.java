package com.learnf.attendance.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
public final class Models {
    private Models() {}
    public record VerifyPin(@NotBlank @Size(max=128) String pin) {}
    public record TrainerVerification(boolean verified, String csrfToken) {}
    public record CreateSession(@NotBlank @Size(max=120) String trainerName, @NotBlank @Size(max=180) String sessionName, @Min(1) @Max(1440) int durationMinutes) {}
    public record IdentifyLearner(@NotBlank @Size(max=128) String employeeId, @NotBlank @Size(max=120) String learnerName) {}
    public record ScanAttendance(@NotBlank @Size(max=1024) String token, @NotBlank @Size(max=128) String employeeId, @NotBlank @Size(max=120) String learnerName) {}
    public record SessionView(UUID sessionId, String sessionName, String trainerName, int durationMinutes, String status, Instant startedAt, Instant endedAt, long presentCount) {}
    public record QrView(String token, String qrImageDataUrl, Instant expiresAt, Instant serverTime, int validForSeconds) {}
    public record LearnerView(String employeeId, String learnerName, Instant createdAt) {}
    public record AttendanceRow(String employeeId, String learnerName, Instant markedAt, String attendanceStatus, int creditedMinutes) {}
    public record SessionAttendance(SessionView session, List<AttendanceRow> records) {}
    public record ScanResult(UUID sessionId, String sessionName, String trainerName, String learnerName, String employeeId, Instant markedAt, String attendanceStatus, int creditedMinutes, BigDecimal creditedHours) {}
    public record HistoryRow(UUID sessionId, String sessionName, String trainerName, Instant trainingDate, Instant markedAt, String attendanceStatus, int creditedMinutes) {}
    public record LearnerHistory(String employeeId, String learnerName, long totalSessions, long totalMinutes, BigDecimal totalHours, List<HistoryRow> records) {}
}
