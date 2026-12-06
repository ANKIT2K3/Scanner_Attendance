package com.learnf.attendance.util;
import com.learnf.attendance.exception.ApiException;
import java.util.Locale;
import org.springframework.http.HttpStatus;
public final class EmployeeIds {
    private EmployeeIds() {}
    public static String normalize(String raw) {
        String result=raw==null ? "" : raw.replaceAll("[\\s\\p{Z}]+", "").toUpperCase(Locale.ROOT);
        if (!result.matches("[A-Z0-9._-]{1,64}")) throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_EMPLOYEE_ID","Use an employee ID of 1–64 letters, numbers, dots, hyphens or underscores.");
        return result;
    }
}
