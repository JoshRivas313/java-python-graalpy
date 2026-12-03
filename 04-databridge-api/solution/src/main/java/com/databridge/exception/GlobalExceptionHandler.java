package com.databridge.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Every error leaves the API as RFC 9457 application/problem+json with a stable "code".
 * Details are fixed texts written here: no stack traces, paths or Python code.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final MediaType PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON;

    @ExceptionHandler(InvalidCsvException.class)
    ResponseEntity<ProblemDetail> invalidCsv(InvalidCsvException e, HttpServletRequest req) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid CSV", e.getMessage(), e.code(), req, null);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    ResponseEntity<ProblemDetail> missingPart(HttpServletRequest req) {
        return problem(HttpStatus.BAD_REQUEST, "Missing file", "The multipart field 'file' is required",
                "MISSING_FILE_PART", req, null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ProblemDetail> tooLarge(HttpServletRequest req) {
        return problem(HttpStatus.PAYLOAD_TOO_LARGE, "File too large", "The file exceeds the 10 MiB limit",
                "FILE_TOO_LARGE", req, null);
    }

    @ExceptionHandler(MultipartException.class)
    ResponseEntity<ProblemDetail> badMultipart(MultipartException e, HttpServletRequest req) {
        log.warn("Malformed multipart request: {}", e.toString());
        return problem(HttpStatus.BAD_REQUEST, "Invalid multipart request", "The multipart body could not be read",
                "INVALID_MULTIPART", req, null);
    }

    @ExceptionHandler({UnsupportedFileTypeException.class, HttpMediaTypeNotSupportedException.class})
    ResponseEntity<ProblemDetail> unsupportedType(Exception e, HttpServletRequest req) {
        String detail = e instanceof UnsupportedFileTypeException ? e.getMessage()
                : "The request must be multipart/form-data";
        return problem(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported media type", detail,
                "UNSUPPORTED_MEDIA_TYPE", req, null);
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    ResponseEntity<ProblemDetail> notAcceptable(HttpServletRequest req) {
        return problem(HttpStatus.NOT_ACCEPTABLE, "Not acceptable",
                "The requested representation is not available for this resource", "NOT_ACCEPTABLE", req, null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ProblemDetail> methodNotAllowed(HttpRequestMethodNotSupportedException e, HttpServletRequest req) {
        ResponseEntity<ProblemDetail> response = problem(HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed",
                "This HTTP method is not supported for this resource", "METHOD_NOT_ALLOWED", req,
                e.getSupportedHttpMethods() == null ? null : headers -> headers.setAllow(e.getSupportedHttpMethods()));
        return response;
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ProblemDetail> notFound(HttpServletRequest req) {
        return problem(HttpStatus.NOT_FOUND, "Not found", "No such resource", "NOT_FOUND", req, null);
    }

    @ExceptionHandler(RuntimeUnavailableException.class)
    ResponseEntity<ProblemDetail> unavailable(RuntimeUnavailableException e, HttpServletRequest req) {
        log.warn("Runtime unavailable ({}): {}", e.code(), e.getMessage());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Service temporarily unavailable", e.getMessage(), e.code(), req,
                headers -> headers.set(HttpHeaders.RETRY_AFTER, String.valueOf(e.retryAfterSeconds())));
    }

    @ExceptionHandler(PythonExecutionException.class)
    ResponseEntity<ProblemDetail> pythonFailure(PythonExecutionException e, HttpServletRequest req) {
        log.error("Python execution failed", e);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Processing failed",
                "The file could not be processed", "PYTHON_EXECUTION_ERROR", req, null);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> unexpected(Exception e, HttpServletRequest req) {
        log.error("Unexpected error", e);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error",
                "An unexpected error occurred", "INTERNAL_ERROR", req, null);
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String title, String detail, String code,
            HttpServletRequest req, java.util.function.Consumer<HttpHeaders> extraHeaders) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, detail);
        body.setTitle(title);
        boolean generic = status == HttpStatus.NOT_FOUND || status == HttpStatus.METHOD_NOT_ALLOWED;
        body.setType(generic ? URI.create("about:blank")
                : URI.create("urn:databridge:problem:" + code.toLowerCase(Locale.ROOT).replace('_', '-')));
        body.setInstance(URI.create(req.getRequestURI()));
        body.setProperty("code", code);
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(status).contentType(PROBLEM_JSON);
        HttpHeaders headers = new HttpHeaders();
        if (extraHeaders != null) {
            extraHeaders.accept(headers);
        }
        return builder.headers(headers).body(body);
    }
}
