package ru.MyCollection.App.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import ru.MyCollection.App.dto.SalesCollectionDto;
import ru.MyCollection.App.service.SalesCollectionService;
import java.security.Principal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/sales/collections")
@PreAuthorize("isAuthenticated()")
public class SalesCollectionController {
    private final SalesCollectionService service;

    @GetMapping
    public ResponseEntity<List<SalesCollectionDto>> findAll(Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(service.findAll(principal.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SalesCollectionDto> getById(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getById(id, principal.getName()));
    }

    @PostMapping
    public ResponseEntity<SalesCollectionDto> create(
            @Valid @RequestBody SalesCollectionDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, principal.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SalesCollectionDto> update(
            @PathVariable Long id,
            @Valid @RequestBody SalesCollectionDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.updateById(id, request, principal.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<SalesCollectionDto> delete(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.deleteById(id, principal.getName()));
    }

    @DeleteMapping("/{id}/permanent")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<SalesCollectionDto> finalDelete(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(service.finalDeleteById(id));
    }
}

