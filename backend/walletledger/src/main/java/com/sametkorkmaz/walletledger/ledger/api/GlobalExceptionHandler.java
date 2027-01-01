package com.sametkorkmaz.walletledger.ledger.api;

import com.sametkorkmaz.walletledger.ledger.domain.ErrorCode;
import com.sametkorkmaz.walletledger.ledger.domain.LedgerRuleException;
import com.sametkorkmaz.walletledger.ledger.service.ConflictException;
import com.sametkorkmaz.walletledger.shared.api.InternalErrorCode;
import com.sametkorkmaz.walletledger.shared.api.RequestErrorCode;
import com.sametkorkmaz.walletledger.shared.domain.NotFoundException;
import com.sametkorkmaz.walletledger.users.domain.EmailAlreadyRegisteredException;
import com.sametkorkmaz.walletledger.users.domain.InvalidCredentialsException;
import com.sametkorkmaz.walletledger.users.domain.UsersRuleException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    private static ProblemDetail problem(HttpStatus status, String title, String errorCode, String detail) {
        log.warn("{} {}", errorCode, detail);
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, detail);
        problemDetail.setTitle(title);
        problemDetail.setProperty("errorCode", errorCode);
        return problemDetail;
    }

    @ExceptionHandler(LedgerRuleException.class)
    public ProblemDetail handleLedgerRule(LedgerRuleException ex) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, ex.getErrorCode().getTitle(), ex.getErrorCode().getCode(), ex.getMessage());
    }

    @ExceptionHandler(UsersRuleException.class)
    public ProblemDetail handleUserRule(UsersRuleException ex) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, ex.getErrorCode().getTitle(), ex.getErrorCode().getCode(), ex.getMessage());
    }

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    public ProblemDetail handleEmailAlreadyRegistered(EmailAlreadyRegisteredException ex) {
        return problem(HttpStatus.CONFLICT, ex.getErrorCode().getTitle(), ex.getErrorCode().getCode(), ex.getMessage());
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ProblemDetail handleInvalidCredentials(InvalidCredentialsException ex) {
        return problem(HttpStatus.UNAUTHORIZED, ex.getErrorCode().getTitle(), ex.getErrorCode().getCode(), ex.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication(AuthenticationException ex) {
        return problem(HttpStatus.UNAUTHORIZED, RequestErrorCode.UNAUTHENTICATED.getTitle(), RequestErrorCode.UNAUTHENTICATED.getCode(), "A valid access token is required");
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException ex) {
        return problem(HttpStatus.CONFLICT, ex.getErrorCode().getTitle(), ex.getErrorCode().getCode(), ex.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Resource not found", ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ProblemDetail handleMissingHeader(MissingRequestHeaderException ex) {
        RequestErrorCode error = RequestErrorCode.MISSING_HEADER;
        return problem(HttpStatus.BAD_REQUEST, error.getTitle(), error.getCode(),
                "Required header " + ex.getHeaderName() + " is missing");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleInvalidParameter(MethodArgumentTypeMismatchException ex) {
        RequestErrorCode error = RequestErrorCode.INVALID_PARAMETER;
        return problem(HttpStatus.BAD_REQUEST, error.getTitle(), error.getCode(),
                "Parameter " + ex.getName() + " has an invalid value");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleInvalidArgument(MethodArgumentNotValidException ex) {
        RequestErrorCode error = RequestErrorCode.INVALID_BODY;
        List<InvalidField> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> new InvalidField(fieldError.getField(), fieldError.getDefaultMessage()))
                .toList();
        ProblemDetail problemDetail = problem(HttpStatus.BAD_REQUEST, error.getTitle(), error.getCode(),
                "Request body has invalid fields");
        problemDetail.setProperty("fieldErrors", fieldErrors);
        return problemDetail;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleMessageNotReadable(HttpMessageNotReadableException ex) {
        RequestErrorCode error = RequestErrorCode.MALFORMED_BODY;
        String propertyName = "";
        if (ex.getCause() instanceof MismatchedInputException mie) {
            propertyName = mie.getPath().stream()
                    .map(JacksonException.Reference::getPropertyName)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining("."));
        }

        if (!propertyName.isEmpty()) {
            return problem(HttpStatus.BAD_REQUEST, error.getTitle(), error.getCode(), "Field " + propertyName + " has an invalid value");
        }
        return problem(HttpStatus.BAD_REQUEST, error.getTitle(), error.getCode(), "Request body is malformed");
    }

    @ExceptionHandler({PessimisticLockingFailureException.class, CannotCreateTransactionException.class})
    public ResponseEntity<ProblemDetail> handleBusy(Exception ex) {
        log.warn("busy: ", ex);
        ResponseEntity.BodyBuilder response = ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE);
        response.header(HttpHeaders.RETRY_AFTER, "1");
        ErrorCode error = ErrorCode.SERVICE_BUSY;
        return response.body(problem(HttpStatus.SERVICE_UNAVAILABLE, error.getTitle(), error.getCode(),
                "The service is busy. Retry the request with the same Idempotency-Key"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleException(Exception ex) {
        if (ex instanceof ErrorResponse er && er.getStatusCode().is4xxClientError()) {
            String errorCode = "REQUEST-" + er.getStatusCode().value() + "-000";
            ProblemDetail problemDetail = er.getBody();
            log.warn("{} {}", errorCode, problemDetail.getDetail());
            problemDetail.setProperty("errorCode", errorCode);
            return ResponseEntity.status(er.getStatusCode()).headers(er.getHeaders()).body(problemDetail);
        }
        log.error("Unexpected error", ex);
        InternalErrorCode error = InternalErrorCode.INTERNAL_SERVER_ERROR;
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error");
        problemDetail.setTitle(error.getTitle());
        problemDetail.setProperty("errorCode", error.getCode());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problemDetail);
    }

    private record InvalidField(String field, String message) {
    }
}
