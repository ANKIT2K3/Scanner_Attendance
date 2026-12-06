package com.learnf.attendance.dto;
import com.fasterxml.jackson.annotation.JsonInclude;
public record ApiResponse<T>(boolean success, @JsonInclude(JsonInclude.Include.ALWAYS) T data, ApiError error) {
    public record ApiError(String code, String message) {}
    public static <T> ApiResponse<T> ok(T data) { return new ApiResponse<>(true, data, null); }
    public static ApiResponse<Void> failure(String code, String message) { return new ApiResponse<>(false, null, new ApiError(code,message)); }
}
