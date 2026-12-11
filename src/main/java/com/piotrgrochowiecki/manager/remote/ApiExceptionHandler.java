package com.piotrgrochowiecki.manager.remote;

import com.piotrgrochowiecki.manager.domain.exception.DataLoaderAlreadyRegisteredException;
import com.piotrgrochowiecki.manager.domain.exception.DataLoaderNotFoundException;
import com.piotrgrochowiecki.manager.domain.exception.InvalidDataLoaderUuidException;
import com.piotrgrochowiecki.manager.domain.exception.ModelAlreadyExistsException;
import com.piotrgrochowiecki.manager.domain.exception.NotFoundException;
import lombok.extern.log4j.Log4j2;
import org.springframework.dao.DataAccessException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.time.Instant;

/**
 * Translates exceptions into RFC 9457 problem details ({@code application/problem+json}).
 * Every body contains standard members plus custom {@code code} and {@code timestamp} properties.
 */
@Log4j2
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(DataLoaderNotFoundException.class)
    ResponseEntity<Object> handleDataLoaderNotFound(DataLoaderNotFoundException e, WebRequest request) {
        return handle(e, HttpStatus.NOT_FOUND, ErrorCode.DATA_LOADER_NOT_FOUND, request);
    }

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<Object> handleNotFound(NotFoundException e, WebRequest request) {
        return handle(e, HttpStatus.NOT_FOUND, ErrorCode.RESOURCE_NOT_FOUND, request);
    }

    @ExceptionHandler(DataLoaderAlreadyRegisteredException.class)
    ResponseEntity<Object> handleDataLoaderAlreadyRegistered(DataLoaderAlreadyRegisteredException e,
                                                             WebRequest request) {
        return handle(e, HttpStatus.CONFLICT, ErrorCode.DATA_LOADER_ALREADY_REGISTERED, request);
    }

    @ExceptionHandler(ModelAlreadyExistsException.class)
    ResponseEntity<Object> handleAlreadyExists(ModelAlreadyExistsException e, WebRequest request) {
        return handle(e, HttpStatus.CONFLICT, ErrorCode.RESOURCE_ALREADY_EXISTS, request);
    }

    @ExceptionHandler(InvalidDataLoaderUuidException.class)
    ResponseEntity<Object> handleInvalidUuid(InvalidDataLoaderUuidException e, WebRequest request) {
        return handle(e, HttpStatus.BAD_REQUEST, ErrorCode.INVALID_REQUEST, request);
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<Object> handleDataAccess(DataAccessException e, WebRequest request) {
        log.error("Database access failure", e);
        return build(HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.SERVICE_UNAVAILABLE,
                "The service is temporarily unable to process the request", e, request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception e, WebRequest request) {
        log.error("Unexpected error", e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR,
                "An unexpected error occurred", e, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode statusCode, WebRequest request) {
        ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, statusCode, request);
        if (response != null && response.getBody() instanceof ProblemDetail problemDetail
                && (problemDetail.getProperties() == null || !problemDetail.getProperties().containsKey("code"))) {
            problemDetail.setType(URI.create(ErrorCode.INVALID_REQUEST.typeUri()));
            problemDetail.setProperty("code", ErrorCode.INVALID_REQUEST.name());
            problemDetail.setProperty("timestamp", Instant.now());
        }
        return response;
    }

    private ResponseEntity<Object> handle(Exception e, HttpStatus status, ErrorCode code, WebRequest request) {
        log.warn("{} ({}): {}", code, status.value(), e.getMessage());
        return build(status, code, e.getMessage(), e, request);
    }

    private ResponseEntity<Object> build(HttpStatus status, ErrorCode code, String detail, Exception e,
                                         WebRequest request) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, detail);
        problemDetail.setType(URI.create(code.typeUri()));
        problemDetail.setTitle(code.getTitle());
        problemDetail.setProperty("code", code.name());
        problemDetail.setProperty("timestamp", Instant.now());
        return handleExceptionInternal(e, problemDetail, new HttpHeaders(), status, request);
    }

}
