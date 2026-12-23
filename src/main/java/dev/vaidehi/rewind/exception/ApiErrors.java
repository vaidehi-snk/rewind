package dev.vaidehi.rewind.exception;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;

@RestControllerAdvice
public class ApiErrors {
    public record ErrorBody(String message) {}

    @ExceptionHandler(IncidentMissing.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorBody missing() { return new ErrorBody("Saved replay not found."); }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorBody invalid(MethodArgumentNotValidException ex) {
        var error = ex.getBindingResult().getFieldError();
        return new ErrorBody(error == null ? "Invalid input" :
                error.getField() + " " + error.getDefaultMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class,
        MethodArgumentTypeMismatchException.class, HandlerMethodValidationException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorBody malformed() {
        return new ErrorBody("Check JSON fields, whole paise amounts, incident ID and page number.");
    }
}
