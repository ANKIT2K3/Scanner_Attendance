package com.learnf.attendance.service;

import com.learnf.attendance.dto.Models.*;
import com.learnf.attendance.entity.*;
import com.learnf.attendance.exception.ApiException;
import com.learnf.attendance.repository.*;
import com.learnf.attendance.util.*;
import java.math.*;
import java.time.Clock;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttendanceService {
    private final SessionRepository sessions;
    private final LearnerRepository learners;
    private final AttendanceRepository attendance;
    private final QrTokenService tokens;
    private final Clock clock;
    public AttendanceService(SessionRepository sessions, LearnerRepository learners, AttendanceRepository attendance, QrTokenService tokens, Clock clock) {
        this.sessions=sessions; this.learners=learners; this.attendance=attendance; this.tokens=tokens; this.clock=clock;
    }
    @Transactional
    public SessionView create(CreateSession request) {
        TrainingSession s=new TrainingSession();
        s.sessionId=UUID.randomUUID(); s.sessionName=request.sessionName().strip(); s.trainerName=request.trainerName().strip();
        s.durationMinutes=request.durationMinutes(); s.status=TrainingSession.Status.ACTIVE;
        s.startedAt=clock.instant(); s.createdAt=s.startedAt;
        sessions.saveAndFlush(s); return view(s);
    }
    @Transactional(readOnly=true)
    public SessionView session(UUID id) { return view(requiredSession(id)); }
    @Transactional(readOnly=true)
    public QrView qr(UUID id) {
        TrainingSession session=requiredSession(id); requireActive(session);
        var issued=tokens.issue(id);
        return new QrView(issued.token(),tokens.imageDataUrl(issued.token()),issued.expiresAt(),issued.serverTime(),QrTokenService.VALID_SECONDS);
    }
    @Transactional(readOnly=true)
    public SessionAttendance sessionAttendance(UUID id) {
        TrainingSession session=requiredSession(id);
        var rows=attendance.findBySessionSessionIdOrderByMarkedAtAsc(id).stream().map(a->new AttendanceRow(a.learner.employeeId,a.learner.learnerName,a.markedAt,a.attendanceStatus,a.creditedMinutes)).toList();
        return new SessionAttendance(view(session),rows);
    }
    @Transactional
    public SessionView end(UUID id) {
        TrainingSession session=sessions.findForUpdate(id).orElseThrow(this::sessionMissing);
        if(session.status==TrainingSession.Status.ACTIVE) {
            session.status=TrainingSession.Status.COMPLETED; session.endedAt=clock.instant();
            sessions.saveAndFlush(session);
        }
        return view(session);
    }
    @Transactional
    public LearnerView identify(IdentifyLearner request) {
        String employeeId=EmployeeIds.normalize(request.employeeId());
        learners.insertIfAbsent(employeeId,request.learnerName().strip());
        Learner learner=requiredLearner(employeeId);
        return new LearnerView(learner.employeeId,learner.learnerName,learner.createdAt);
    }
    @Transactional
    public ScanResult scan(ScanAttendance request) {
        var verified=tokens.verify(request.token());
        // All scans and end-session take the same row lock. The transaction that
        // acquires it first determines whether this attendance precedes closure.
        TrainingSession session=sessions.findForUpdate(verified.sessionId()).orElseThrow(this::sessionMissing);
        tokens.verify(request.token()); // A token can expire while waiting for a lock.
        requireActive(session);
        Learner learner=requiredLearner(EmployeeIds.normalize(request.employeeId()));
        if(attendance.existsBySessionSessionIdAndLearnerLearnerId(session.sessionId,learner.learnerId))
            throw new ApiException(HttpStatus.CONFLICT,"ALREADY_RECORDED","Attendance is already recorded for this session. No additional learning hours were awarded.");
        Attendance entry=new Attendance();
        entry.session=session; entry.learner=learner; entry.attendanceStatus="PRESENT";
        entry.markedAt=clock.instant(); entry.creditedMinutes=session.durationMinutes;
        attendance.saveAndFlush(entry); // Composite database uniqueness is the final safeguard.
        return new ScanResult(session.sessionId,session.sessionName,session.trainerName,learner.learnerName,learner.employeeId,entry.markedAt,entry.attendanceStatus,entry.creditedMinutes,hours(entry.creditedMinutes));
    }
    @Transactional(readOnly=true)
    public LearnerHistory history(String rawId) {
        Learner learner=requiredLearner(EmployeeIds.normalize(rawId));
        var entries=attendance.findByLearnerEmployeeIdOrderByMarkedAtDesc(learner.employeeId);
        long total=entries.stream().mapToLong(a->a.creditedMinutes).sum();
        var rows=entries.stream().map(a->new HistoryRow(a.session.sessionId,a.session.sessionName,a.session.trainerName,a.session.startedAt,a.markedAt,a.attendanceStatus,a.creditedMinutes)).toList();
        return new LearnerHistory(learner.employeeId,learner.learnerName,entries.size(),total,hours(total),rows);
    }
    private SessionView view(TrainingSession s) {
        return new SessionView(s.sessionId,s.sessionName,s.trainerName,s.durationMinutes,s.status.name(),s.startedAt,s.endedAt,attendance.countBySessionSessionId(s.sessionId));
    }
    private TrainingSession requiredSession(UUID id) { return sessions.findById(id).orElseThrow(this::sessionMissing); }
    private Learner requiredLearner(String id) { return learners.findByEmployeeId(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"LEARNER_NOT_FOUND","Enter your employee ID and name, then select Continue before scanning.")); }
    private ApiException sessionMissing() { return new ApiException(HttpStatus.NOT_FOUND,"SESSION_NOT_FOUND","This training session could not be found."); }
    private void requireActive(TrainingSession s) {
        if(s.status!=TrainingSession.Status.ACTIVE) throw new ApiException(HttpStatus.GONE,"SESSION_ENDED","This training session has ended. Attendance is now closed.");
    }
    private BigDecimal hours(long minutes) { return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60),4,RoundingMode.HALF_UP).stripTrailingZeros(); }
}
