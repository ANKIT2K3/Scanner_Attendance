package com.learnf.attendance.entity;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="attendance", uniqueConstraints=@UniqueConstraint(name="uq_attendance_session_learner", columnNames={"session_id","learner_id"}))
public class Attendance {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="attendance_id") public Long attendanceId;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="session_id", nullable=false) public TrainingSession session;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="learner_id", nullable=false) public Learner learner;
    @Column(name="attendance_status", nullable=false, length=16) public String attendanceStatus;
    @Column(name="marked_at", nullable=false) public Instant markedAt;
    @Column(name="credited_minutes", nullable=false) public int creditedMinutes;
}
