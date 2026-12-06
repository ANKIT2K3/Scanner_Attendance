package com.learnf.attendance.exception;
import com.learnf.attendance.dto.ApiResponse;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.*;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log=LoggerFactory.getLogger(ApiExceptionHandler.class);
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiResponse<Void>> api(ApiException e) { return ResponseEntity.status(e.status).body(ApiResponse.failure(e.code,e.getMessage())); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> validation(MethodArgumentNotValidException e) {
        var error=e.getBindingResult().getFieldErrors().getFirst();
        return ResponseEntity.badRequest().body(ApiResponse.failure("VALIDATION_ERROR", error.getField()+" "+error.getDefaultMessage()));
    }
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class, ConstraintViolationException.class})
    public ResponseEntity<ApiResponse<Void>> invalid(Exception e) { return ResponseEntity.badRequest().body(ApiResponse.failure("INVALID_REQUEST","Please check the request format and required fields.")); }
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> missing(Exception e) { return ResponseEntity.status(404).body(ApiResponse.failure("NOT_FOUND","This resource could not be found.")); }
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> method(Exception e) { return ResponseEntity.status(405).body(ApiResponse.failure("METHOD_NOT_ALLOWED","This HTTP method is not supported for this resource.")); }
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> media(Exception e) { return ResponseEntity.status(415).body(ApiResponse.failure("UNSUPPORTED_MEDIA_TYPE","Submit this request using application/json.")); }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> integrity(DataIntegrityViolationException e) {
        return ResponseEntity.status(409).body(ApiResponse.failure("RECORD_CONFLICT","This record already exists. Refresh and try again."));
    }
    @ExceptionHandler({CannotAcquireLockException.class, QueryTimeoutException.class})
    public ResponseEntity<ApiResponse<Void>> busy(Exception e) { return ResponseEntity.status(503).body(ApiResponse.failure("SERVER_BUSY","The session is busy. Please try scanning again.")); }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> unexpected(Exception e) {
        log.error("Unhandled API failure: {}",e.getClass().getSimpleName());
        return ResponseEntity.status(500).body(ApiResponse.failure("SERVER_ERROR","The server could not complete the request. Please try again."));
    }
}
