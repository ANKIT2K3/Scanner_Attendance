package com.learnf.attendance.entity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="training_sessions")
public class TrainingSession {
    public enum Status { ACTIVE, COMPLETED }
    @Id @Column(name="session_id") public UUID sessionId;
    @Column(name="session_name", nullable=false, length=180) public String sessionName;
    @Column(name="trainer_name", nullable=false, length=120) public String trainerName;
    @Column(name="duration_minutes", nullable=false) public int durationMinutes;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=16) public Status status;
    @Column(name="started_at", nullable=false) public Instant startedAt;
    @Column(name="ended_at") public Instant endedAt;
    @Column(name="created_at", nullable=false) public Instant createdAt;
}
