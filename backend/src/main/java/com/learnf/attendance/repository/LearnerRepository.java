package com.learnf.attendance.repository;
import com.learnf.attendance.entity.Learner;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface LearnerRepository extends JpaRepository<Learner, Long> {
    Optional<Learner> findByEmployeeId(String employeeId);
    @Modifying @Query(value="INSERT INTO learners(employee_id,learner_name,created_at) VALUES (:employeeId,:name,CURRENT_TIMESTAMP) ON CONFLICT(employee_id) DO NOTHING", nativeQuery=true)
    int insertIfAbsent(@Param("employeeId") String employeeId, @Param("name") String name);
}
