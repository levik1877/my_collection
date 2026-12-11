package ru.MyCollection.App.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import ru.MyCollection.App.dto.*;
import ru.MyCollection.App.service.CommunityService;
import java.security.Principal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/communities")
@PreAuthorize("isAuthenticated()")
public class CommunityController {
    private final CommunityService service;

    @PreAuthorize("permitAll()")
    @GetMapping
    public ResponseEntity<List<CommunityDto>> findAll(Principal principal, @RequestParam(required = false) Long tagId) {
        return ResponseEntity.status(HttpStatus.OK).body(service.findAll(principal == null ? null : principal.getName(), tagId));
    }

    @PreAuthorize("permitAll()")
    @GetMapping("/{id}")
    public ResponseEntity<CommunityDto> getById(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getById(id, principal == null ? null : principal.getName()));
    }

    @PostMapping
    public ResponseEntity<CommunityDto> create(
            @Valid @RequestBody CommunityDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, principal.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CommunityDto> update(
            @PathVariable Long id,
            @Valid @RequestBody CommunityDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.updateById(id, request, principal.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<CommunityDto> delete(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.deleteById(id, principal.getName()));
    }

    @DeleteMapping("/{id}/permanent")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<CommunityDto> finalDelete(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(service.finalDeleteById(id));
    }
}

