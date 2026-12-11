package com.alexu.cse223.labyrinth.api;

import com.alexu.cse223.labyrinth.facade.ConflictException;
import com.alexu.cse223.labyrinth.facade.InvalidRequestException;
import com.alexu.cse223.labyrinth.facade.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns every failure of the REST layer into the same JSON error body (RFC 9457 "problem detail":
 * {@code type}, {@code title}, {@code status}, {@code detail}, {@code instance}).
 *
 * <ul>
 *   <li>400 - invalid request: bad direction, wall or edge of the maze, blank fields, malformed JSON;</li>
 *   <li>404 - unknown game, maze or level (and unknown URLs);</li>
 *   <li>409 - the game is already finished;</li>
 *   <li>405 / 415 - wrong HTTP method or media type (handled by the Spring base class);</li>
 *   <li>500 - anything unexpected, with a generic message: no stack trace and no internal text reaches the client.</li>
 * </ul>
 *
 * <p>The class extends {@link ResponseEntityExceptionHandler} so that the exceptions raised by Spring MVC itself
 * (unknown URL, wrong method, unsupported media type...) get the same body shape as our own errors, instead of
 * Spring Boot's default error JSON.</p>
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /**
     * Maps a rejected request (bad direction, wall, blank field) to 400 Bad Request.
     *
     * @param exception the facade's invalid-request exception
     * @param request   the current HTTP request
     * @return the problem body with status 400
     */
    @ExceptionHandler(InvalidRequestException.class)
    public ProblemDetail handleInvalidRequest(InvalidRequestException exception, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage(), request.getRequestURI());
    }

    /**
     * Maps an unknown game, maze or level to 404 Not Found.
     *
     * @param exception the facade's not-found exception
     * @param request   the current HTTP request
     * @return the problem body with status 404
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException exception, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, exception.getMessage(), request.getRequestURI());
    }

    /**
     * Maps a move on a finished game to 409 Conflict.
     *
     * @param exception the facade's conflict exception
     * @param request   the current HTTP request
     * @return the problem body with status 409
     */
    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException exception, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, exception.getMessage(), request.getRequestURI());
    }

    /**
     * Last line of defence: any other exception becomes a 500 with a generic message. The real cause is only logged.
     *
     * @param exception the unexpected exception
     * @param request   the current HTTP request
     * @return the problem body with status 500 and no internal details
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception, HttpServletRequest request) {
        LOG.error("Unexpected error while handling {}", request.getRequestURI(), exception);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error", request.getRequestURI());
    }

    /**
     * Keeps the friendly 400 message for a missing or unreadable JSON body, in the common body shape.
     */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String path = request instanceof ServletWebRequest web ? web.getRequest().getRequestURI() : null;
        ProblemDetail body = problem(HttpStatus.BAD_REQUEST, "Request body is missing or malformed", path);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).headers(headers).body(body);
    }

    private static ProblemDetail problem(HttpStatus status, String detail, String path) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(status.getReasonPhrase());
        if (path != null) {
            try {
                problem.setInstance(URI.create(path));
            } catch (IllegalArgumentException ignored) {
                // A path that is not a valid URI is simply left out of the error body.
            }
        }
        return problem;
    }
}
