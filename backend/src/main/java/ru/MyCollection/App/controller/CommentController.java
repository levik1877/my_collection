package ru.MyCollection.App.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import ru.MyCollection.App.dto.*;
import ru.MyCollection.App.service.CommentService;
import java.security.Principal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/comments")
@PreAuthorize("isAuthenticated()")
public class CommentController {
    private final CommentService service;

    @PreAuthorize("permitAll()")
    @GetMapping
    public ResponseEntity<PageDto<CommentDto>> findAll(
            Principal principal,
            @RequestParam(required = false) Long postId,
            @RequestParam(required = false) Long parentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.findAll(
                principal == null ? null : principal.getName(), postId, parentId, page, size));
    }

    @PreAuthorize("permitAll()")
    @GetMapping("/{id}")
    public ResponseEntity<CommentDto> getById(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getById(id, principal == null ? null : principal.getName()));
    }

    @PutMapping("/{id}/vote")
    public ResponseEntity<VoteDto> vote(
            @PathVariable Long id,
            @Valid @RequestBody VoteRequestDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.vote(id, request, principal.getName()));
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

