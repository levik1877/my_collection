package ru.MyCollection.App.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import ru.MyCollection.App.dto.CommentDto;
import ru.MyCollection.App.service.CommentService;
import java.security.Principal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/comments")
@PreAuthorize("isAuthenticated()")
public class CommentController {
    private final CommentService service;

    @GetMapping
    public ResponseEntity<List<CommentDto>> findAll(Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(service.findAll(principal.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CommentDto> getById(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getById(id, principal.getName()));
    }

    @PostMapping
    public ResponseEntity<CommentDto> create(
            @Valid @RequestBody CommentDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, principal.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CommentDto> update(
            @PathVariable Long id,
            @Valid @RequestBody CommentDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.updateById(id, request, principal.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<CommentDto> delete(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.deleteById(id, principal.getName()));
    }

    @DeleteMapping("/{id}/permanent")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<CommentDto> finalDelete(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(service.finalDeleteById(id));
    }
}

