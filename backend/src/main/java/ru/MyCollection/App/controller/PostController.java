package ru.MyCollection.App.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import ru.MyCollection.App.dto.*;
import ru.MyCollection.App.service.PostService;
import java.security.Principal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/posts")
@PreAuthorize("isAuthenticated()")
public class PostController {
    private final PostService service;

    @PreAuthorize("permitAll()")
    @GetMapping
    public ResponseEntity<PageDto<PostDto>> findAll(
            Principal principal,
            @RequestParam(required = false) Long communityId,
            @RequestParam(required = false) Long tagId,
            @RequestParam(defaultValue = "new") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.findAll(
                principal == null ? null : principal.getName(), communityId, tagId, page, size, sort));
    }

    @PreAuthorize("permitAll()")
    @GetMapping("/{id}")
    public ResponseEntity<PostDto> getById(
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
    public ResponseEntity<PostDto> create(
            @Valid @RequestBody PostDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, principal.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PostDto> update(
            @PathVariable Long id,
            @Valid @RequestBody PostDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.updateById(id, request, principal.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<PostDto> delete(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.deleteById(id, principal.getName()));
    }

    @DeleteMapping("/{id}/permanent")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<PostDto> finalDelete(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(service.finalDeleteById(id));
    }
}

