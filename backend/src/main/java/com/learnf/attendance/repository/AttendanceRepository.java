package com.learnf.attendance.repository;
import com.learnf.attendance.entity.Attendance;
import java.util.*;
import org.springframework.data.jpa.repository.*;
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    boolean existsBySessionSessionIdAndLearnerLearnerId(UUID sessionId, Long learnerId);
    long countBySessionSessionId(UUID sessionId);
    @EntityGraph(attributePaths={"learner","session"})
    List<Attendance> findBySessionSessionIdOrderByMarkedAtAsc(UUID sessionId);
    @EntityGraph(attributePaths={"learner","session"})
    List<Attendance> findByLearnerEmployeeIdOrderByMarkedAtDesc(String employeeId);
}
