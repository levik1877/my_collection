package ru.MyCollection.App.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import ru.MyCollection.App.dto.CommentReportDto;
import ru.MyCollection.App.service.CommentReportService;
import java.security.Principal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/comment-reports")
@PreAuthorize("isAuthenticated()")
public class CommentReportController {
    private final CommentReportService service;

    @GetMapping
    public ResponseEntity<List<CommentReportDto>> findAll(Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(service.findAll(principal.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CommentReportDto> getById(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getById(id, principal.getName()));
    }

    @PostMapping
    public ResponseEntity<CommentReportDto> create(
            @Valid @RequestBody CommentReportDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, principal.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CommentReportDto> update(
            @PathVariable Long id,
            @Valid @RequestBody CommentReportDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.updateById(id, request, principal.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<CommentReportDto> delete(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.deleteById(id, principal.getName()));
    }

    @DeleteMapping("/{id}/permanent")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<CommentReportDto> finalDelete(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(service.finalDeleteById(id));
    }
}

