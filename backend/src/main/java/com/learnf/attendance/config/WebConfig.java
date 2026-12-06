package com.learnf.attendance.config;

import com.learnf.attendance.exception.ApiException;
import jakarta.servlet.http.*;
import java.net.URI;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.*;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final TrainerAccess trainers;
    public WebConfig(TrainerAccess trainers) { this.trainers=trainers; }
    @Override public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override public boolean preHandle(HttpServletRequest request,HttpServletResponse response,Object handler) {
                response.setHeader("X-Content-Type-Options","nosniff");
                response.setHeader("X-Frame-Options","SAMEORIGIN");
                response.setHeader("Referrer-Policy","same-origin");
                response.setHeader("Permissions-Policy","camera=(self), microphone=()");
                return true;
            }
        }).addPathPatterns("/**");
        // Let Spring match decoded route paths, rather than comparing a raw URI
        // that may contain percent-encoded characters.
        registry.addInterceptor(new HandlerInterceptor() {
            @Override public boolean preHandle(HttpServletRequest request,HttpServletResponse response,Object handler) {
                response.setHeader("Cache-Control","no-store");
                if(mutating(request)) requireSameOrigin(request);
                return true;
            }
        }).addPathPatterns("/api/**");
        registry.addInterceptor(new HandlerInterceptor() {
            @Override public boolean preHandle(HttpServletRequest request,HttpServletResponse response,Object handler) {
                trainers.require(request);
                if(mutating(request)) trainers.requireCsrf(request);
                return true;
            }
        }).addPathPatterns("/api/sessions","/api/sessions/**");
    }
    private boolean mutating(HttpServletRequest request) {
        return !request.getMethod().equals("GET") && !request.getMethod().equals("HEAD") && !request.getMethod().equals("OPTIONS");
    }
    private void requireSameOrigin(HttpServletRequest request) {
        if("cross-site".equalsIgnoreCase(request.getHeader("Sec-Fetch-Site"))) throw crossOrigin();
        String origin=request.getHeader("Origin");
        if(origin==null) return;
        try {
            URI source=URI.create(origin);
            int originPort=source.getPort()==-1 ? ("https".equalsIgnoreCase(source.getScheme()) ? 443 : 80) : source.getPort();
            if(!request.getScheme().equalsIgnoreCase(source.getScheme()) || !request.getServerName().equalsIgnoreCase(source.getHost()) || request.getServerPort()!=originPort) throw crossOrigin();
        } catch(IllegalArgumentException e) { throw crossOrigin(); }
    }
    private ApiException crossOrigin() { return new ApiException(HttpStatus.FORBIDDEN,"CROSS_ORIGIN_DENIED","Please submit attendance from this application’s own page."); }
}
