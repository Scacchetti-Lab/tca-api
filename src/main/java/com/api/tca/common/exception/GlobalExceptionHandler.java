package com.api.tca.common.exception;

import com.api.tca.common.ai.dto.response.ResponseModelDto;
import com.api.tca.common.exception.custom.FailOnPredictException;
import com.api.tca.common.model.ApiResponse;
import com.api.tca.common.model.FailureResult;
import com.api.tca.common.voicer.exception.InvalidKeyException;
import com.api.tca.domain.chat.exception.InvalidTItleException;
import com.api.tca.domain.chat.exception.MessageSendFailedException;
import com.api.tca.domain.email.exception.EmailFailed;
import com.api.tca.domain.meeting.exception.analyses.FailedOnEmbeddingException;
import com.api.tca.domain.meeting.exception.rules.InvalidFileUploadedException;
import com.api.tca.domain.meeting.exception.rules.MeetingAlreadyExistsException;
import com.api.tca.domain.meeting.exception.rules.MeetingValidateException;
import com.api.tca.domain.meeting.exception.rules.StakeholderListAlreadyAddedException;
import com.api.tca.domain.transcript.exceptions.TranscriptProcessErrorException;
import com.api.tca.domain.user.exception.PasswordsAreEquals;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.List;
import java.util.NoSuchElementException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(HttpClientErrorException.class)
    public ResponseEntity<ApiResponse<ResponseModelDto<?>>> handleHttpClientErrorException(HttpClientErrorException ex) {
        ResponseModelDto<?> body = null;
        String message = ex.getStatusText();
        try {
            body = ex.getResponseBodyAs(ResponseModelDto.class);
            if (body != null && body.message() != null) message = body.message();
        } catch (Exception ignored) {}
        var serverResponse = new ApiResponse<ResponseModelDto<?>>(
                ex.getStatusCode().toString(), message, body, false
        );
        return ResponseEntity.status(ex.getStatusCode()).body(serverResponse);
    }

    @ExceptionHandler({HttpServerErrorException.class, ResourceAccessException.class})
    public ResponseEntity<ApiResponse<?>> handleExternalServiceFailure(Exception ex) {
        var status = ex instanceof HttpServerErrorException
                ? HttpStatus.BAD_GATEWAY : HttpStatus.SERVICE_UNAVAILABLE;
        var serverResponse = new FailureResult<>(HttpStatus.UNSUPPORTED_MEDIA_TYPE, String.valueOf(status.value()),
                "Falha ao se comunicar com o serviço externo");
        return ResponseEntity.status(status).body(serverResponse);
    }

    @ExceptionHandler(InvalidFileUploadedException.class)
    public ResponseEntity<ApiResponse<?>> handleInvalidFile(InvalidFileUploadedException ex) {
        var serverResponse = new FailureResult<>(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ex.getMessage(), null);
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(serverResponse);
    }

    @ExceptionHandler(InvalidKeyException.class)
    public ResponseEntity<ApiResponse<?>> handleInvalidVoicerKeyException(InvalidKeyException ex) {
        var serverResponse = new FailureResult<>(HttpStatus.UNAUTHORIZED, ex.getMessage(), null);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(serverResponse);
    }

    @ExceptionHandler({FailedOnEmbeddingException.class, TranscriptProcessErrorException.class})
    public ResponseEntity<ApiResponse<?>> handleTranscriptProcessException(RuntimeException ex) {
        var serverResponse = new FailureResult<>(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), null);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(serverResponse);
    }

    @ExceptionHandler(FailOnPredictException.class)
    public ResponseEntity<ApiResponse<?>> handlePredictConflict(FailOnPredictException ex) {
        var serverResponse = new FailureResult<>(HttpStatus.CONFLICT, ex.getMessage(), null);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(serverResponse);
    }

    @ExceptionHandler({
            StakeholderListAlreadyAddedException.class,
            MeetingValidateException.class,
            MeetingAlreadyExistsException.class})
    public ResponseEntity<ApiResponse<?>> handleMeetingBadRequests(RuntimeException ex) {
        var serverResponse = new FailureResult<>(HttpStatus.BAD_REQUEST, ex.getMessage(), null);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(serverResponse);
    }

    @ExceptionHandler({RuntimeException.class, NoSuchElementException.class})
    public ResponseEntity<ApiResponse<?>> handleNotFound(RuntimeException ex) {
        var serverResponse = ApiResponse.invalid("404", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(serverResponse);
    }

    @ExceptionHandler(EmailFailed.class)
    public ResponseEntity<ApiResponse<?>> handleEmailFailed(EmailFailed ex) {
        var serverResponse = ApiResponse.invalid("424", ex.getMessage());
        return ResponseEntity.status(HttpStatus.FAILED_DEPENDENCY).body(serverResponse);
    }

    @ExceptionHandler({InvalidTItleException.class, MessageSendFailedException.class})
    public ResponseEntity<ApiResponse<?>> handleInvalidTitle(InvalidTItleException ex) {
        var serverResponse = ApiResponse.invalid("400", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(serverResponse);
    }

    @ExceptionHandler(PasswordsAreEquals.class)
    public ResponseEntity<ApiResponse<?>> handlePasswordAreEquals(PasswordsAreEquals ex) {
        var serverResponse = ApiResponse.invalid("400", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(serverResponse);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<List<FieldDataErrors>>> handleBadRequest(MethodArgumentNotValidException ex) {
        var errors = ex.getFieldErrors();
        var data = errors.stream().map(FieldDataErrors::new).toList();
        return ResponseEntity.badRequest().body(new ApiResponse<>("400", "Dados inválidos ou insuficientes", data, false));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public  ResponseEntity<ApiResponse<?>> handleBadCredentials() {
        var serverResponse = ApiResponse.invalid("401", "Credenciais Inválidas");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(serverResponse);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<?>> handleAuthentication() {
        var serverResponse = ApiResponse.invalid("401", "Falha ao se autenticar");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(serverResponse);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public  ResponseEntity<ApiResponse<?>> handleAccessDenied() {
        var serverResponse = ApiResponse.invalid("403", "Acesso Negado");
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(serverResponse);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<?>> handleInternalServerError(Exception e) {
        var serverResponse = ApiResponse.invalid("500", e.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(serverResponse);
    }

    private record FieldDataErrors(String field, String message) {
        public FieldDataErrors(FieldError fieldError) {
            this(fieldError.getField(), fieldError.getDefaultMessage());
        }
    }

    @ExceptionHandler(WebClientResponseException.class)
    public ResponseEntity<ApiResponse<?>> handleWebClientResponseException(WebClientResponseException ex) {
        System.out.println(ex.getMessage());
        var serverResponse = ApiResponse.invalid(ex.getStatusText(), "Ocorreu uma falha na Stream do voicer");
        return ResponseEntity.status(ex.getStatusCode()).body(serverResponse);
    }
}
