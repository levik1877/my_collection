package ru.MyCollection.App.controller;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import lombok.RequiredArgsConstructor;
import ru.MyCollection.App.dto.MessageDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequiredArgsConstructor
public class MainController {

    @GetMapping("/unsecured")
    public ResponseEntity<MessageDto> unsecuredData() {
        return ResponseEntity.status(HttpStatus.OK).body(new MessageDto("Unsecured data"));
    }

    @GetMapping("/secured")
    public ResponseEntity<MessageDto> securedData() {
        return ResponseEntity.status(HttpStatus.OK).body(new MessageDto("Secured data"));
    }

    @GetMapping("/admin")
    public ResponseEntity<MessageDto> adminData() {
        return ResponseEntity.status(HttpStatus.OK).body(new MessageDto("Admin data"));
    }

    @GetMapping("/info")
    public ResponseEntity<MessageDto> userData(Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(new MessageDto(principal.getName()));
    }
}
