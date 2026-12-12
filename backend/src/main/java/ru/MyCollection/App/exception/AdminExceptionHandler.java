package ru.MyCollection.App.exception;

import jakarta.persistence.PersistenceException;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.MyCollection.App.controller.AdminController;
import ru.MyCollection.App.dto.ErrorResponseDto;
import java.time.LocalDateTime;

@Order(-1)
@RestControllerAdvice(assignableTypes = AdminController.class)
public class AdminExceptionHandler {
    @ExceptionHandler({DataIntegrityViolationException.class, PersistenceException.class})
    public ResponseEntity<ErrorResponseDto> conflict(Exception exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponseDto("Conflict",
                "Record conflicts with an existing record or is referenced by other records", LocalDateTime.now()));
    }
}
