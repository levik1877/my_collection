package ru.MyCollection.App.exception;
import org.springframework.core.annotation.Order;
import org.springframework.core.Ordered;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import ru.MyCollection.App.dto.BanDto;
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BanExceptionHandler {
    @ExceptionHandler(BannedException.class)
    public ResponseEntity<BanDto> handle(BannedException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(exception.getBan());
    }
}
