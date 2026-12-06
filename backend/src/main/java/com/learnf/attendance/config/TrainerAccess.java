package com.learnf.attendance.config;

import com.learnf.attendance.dto.Models.TrainerVerification;
import com.learnf.attendance.exception.ApiException;
import jakarta.servlet.http.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class TrainerAccess {
    public static final String VERIFIED="trainerVerified", CSRF="trainerCsrf", ACTIVE="activeSessionId", OWNED="ownedSessionIds";
    private final byte[] pinHash;
    private final SecureRandom random=new SecureRandom();
    public TrainerAccess(@Value("${app.trainer-pin}") String pin) {
        if(pin.length()<4 || pin.length()>128) throw new IllegalArgumentException("TRAINER_PIN must be between 4 and 128 characters.");
        pinHash=hash(pin);
    }
    public TrainerVerification verify(String pin,HttpServletRequest request) {
        if(!MessageDigest.isEqual(pinHash,hash(pin))) throw new ApiException(HttpStatus.UNAUTHORIZED,"INVALID_PIN","That trainer PIN is incorrect. Please try again.");
        HttpSession session=request.getSession(true);
        request.changeSessionId();
        session.setAttribute(VERIFIED,true);
        byte[] nonce=new byte[32]; random.nextBytes(nonce);
        String csrf=Base64.getUrlEncoder().withoutPadding().encodeToString(nonce);
        session.setAttribute(CSRF,csrf);
        if(session.getAttribute(OWNED)==null) session.setAttribute(OWNED,ConcurrentHashMap.<UUID>newKeySet());
        return new TrainerVerification(true,csrf);
    }
    public TrainerVerification status(HttpServletRequest request) {
        HttpSession session=request.getSession(false);
        boolean verified=session!=null && Boolean.TRUE.equals(session.getAttribute(VERIFIED));
        return new TrainerVerification(verified,verified ? (String) session.getAttribute(CSRF) : null);
    }
    public HttpSession require(HttpServletRequest request) {
        HttpSession session=request.getSession(false);
        if(session==null || !Boolean.TRUE.equals(session.getAttribute(VERIFIED)))
            throw new ApiException(HttpStatus.UNAUTHORIZED,"TRAINER_AUTH_REQUIRED","Enter your trainer PIN to continue.");
        return session;
    }
    @SuppressWarnings("unchecked")
    public void requireOwned(HttpServletRequest request,UUID id) {
        HttpSession session=require(request);
        Set<UUID> owned=(Set<UUID>)session.getAttribute(OWNED);
        if(owned==null || !owned.contains(id)) throw new ApiException(HttpStatus.FORBIDDEN,"SESSION_ACCESS_DENIED","This session belongs to another trainer browser.");
    }
    @SuppressWarnings("unchecked")
    public void remember(HttpSession session,UUID id) {
        ((Set<UUID>)session.getAttribute(OWNED)).add(id); session.setAttribute(ACTIVE,id);
    }
    public void requireCsrf(HttpServletRequest request) {
        HttpSession session=require(request);
        String actual=request.getHeader("X-CSRF-Token"), expected=(String)session.getAttribute(CSRF);
        if(actual==null || expected==null || !MessageDigest.isEqual(actual.getBytes(StandardCharsets.UTF_8),expected.getBytes(StandardCharsets.UTF_8)))
            throw new ApiException(HttpStatus.FORBIDDEN,"CSRF_INVALID","Your trainer session changed. Refresh the page and try again.");
    }
    private byte[] hash(String value) {
        try { return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)); }
        catch(NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
