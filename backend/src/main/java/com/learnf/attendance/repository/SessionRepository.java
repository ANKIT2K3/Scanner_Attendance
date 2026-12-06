package com.learnf.attendance.repository;
import com.learnf.attendance.entity.TrainingSession;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface SessionRepository extends JpaRepository<TrainingSession, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select s from TrainingSession s where s.sessionId = :id")
    Optional<TrainingSession> findForUpdate(@Param("id") UUID id);
}
