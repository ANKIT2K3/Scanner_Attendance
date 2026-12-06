package com.learnf.attendance.entity;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="learners")
public class Learner {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="learner_id") public Long learnerId;
    @Column(name="employee_id", nullable=false, unique=true, length=64) public String employeeId;
    @Column(name="learner_name", nullable=false, length=120) public String learnerName;
    @Column(name="created_at", nullable=false) public Instant createdAt;
}
