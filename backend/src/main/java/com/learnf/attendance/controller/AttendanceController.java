package com.learnf.attendance.controller;

import com.learnf.attendance.config.TrainerAccess;
import com.learnf.attendance.dto.ApiResponse;
import com.learnf.attendance.dto.Models.*;
import com.learnf.attendance.exception.ApiException;
import com.learnf.attendance.service.AttendanceService;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api")
public class AttendanceController {
    private final AttendanceService service;
    private final TrainerAccess access;
    public AttendanceController(AttendanceService service,TrainerAccess access) { this.service=service; this.access=access; }
    @PostMapping(value="/trainer/verify",consumes=MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<TrainerVerification> verify(@Valid @RequestBody VerifyPin input,HttpServletRequest request) {
        return ApiResponse.ok(access.verify(input.pin(),request));
    }
    @GetMapping("/trainer/verify")
    public ApiResponse<TrainerVerification> trainerStatus(HttpServletRequest request) { return ApiResponse.ok(access.status(request)); }
    @PostMapping(value="/sessions",consumes=MediaType.APPLICATION_JSON_VALUE) @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SessionView> create(@Valid @RequestBody CreateSession input,HttpServletRequest request) {
        HttpSession browser=access.require(request);
        synchronized(browser) {
            UUID current=(UUID)browser.getAttribute(TrainerAccess.ACTIVE);
            if(current!=null && service.session(current).status().equals("ACTIVE"))
                throw new ApiException(HttpStatus.CONFLICT,"ACTIVE_SESSION_EXISTS","End your active session before starting another.");
            SessionView session=service.create(input); access.remember(browser,session.sessionId());
            return ApiResponse.ok(session);
        }
    }
    @GetMapping("/sessions/active")
    public ApiResponse<SessionView> active(HttpServletRequest request) {
        HttpSession browser=access.require(request);
        UUID id=(UUID)browser.getAttribute(TrainerAccess.ACTIVE);
        if(id==null) return ApiResponse.ok(null);
        SessionView session=service.session(id);
        return ApiResponse.ok(session.status().equals("ACTIVE") ? session : null);
    }
    @GetMapping("/sessions/{id}/qr")
    public ApiResponse<QrView> qr(@PathVariable UUID id,HttpServletRequest request) { access.requireOwned(request,id); return ApiResponse.ok(service.qr(id)); }
    @GetMapping("/sessions/{id}/attendance")
    public ApiResponse<SessionAttendance> attendance(@PathVariable UUID id,HttpServletRequest request) { access.requireOwned(request,id); return ApiResponse.ok(service.sessionAttendance(id)); }
    @PostMapping("/sessions/{id}/end")
    public ApiResponse<SessionView> end(@PathVariable UUID id,HttpServletRequest request) {
        access.requireOwned(request,id);
        synchronized(access.require(request)) {
            SessionView ended=service.end(id);
            if(id.equals(access.require(request).getAttribute(TrainerAccess.ACTIVE))) access.require(request).removeAttribute(TrainerAccess.ACTIVE);
            return ApiResponse.ok(ended);
        }
    }
    @PostMapping(value="/learners",consumes=MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<LearnerView> learner(@Valid @RequestBody IdentifyLearner input) { return ApiResponse.ok(service.identify(input)); }
    @PostMapping(value="/attendance/scan",consumes=MediaType.APPLICATION_JSON_VALUE) @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ScanResult> scan(@Valid @RequestBody ScanAttendance input) { return ApiResponse.ok(service.scan(input)); }
    @GetMapping("/learners/{employeeId}/history")
    public ApiResponse<LearnerHistory> history(@PathVariable String employeeId) { return ApiResponse.ok(service.history(employeeId)); }
}
