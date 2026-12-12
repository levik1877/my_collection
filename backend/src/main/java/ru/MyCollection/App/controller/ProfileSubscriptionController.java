package ru.MyCollection.App.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import ru.MyCollection.App.dto.ProfileSubscriptionDto;
import ru.MyCollection.App.service.ProfileSubscriptionService;
import java.security.Principal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/profile-subscriptions")
@PreAuthorize("isAuthenticated()")
public class ProfileSubscriptionController {
    private final ProfileSubscriptionService service;

    @GetMapping
    public ResponseEntity<List<ProfileSubscriptionDto>> findAll(Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(service.findAll(principal.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProfileSubscriptionDto> getById(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getById(id, principal.getName()));
    }

    @PostMapping
    public ResponseEntity<ProfileSubscriptionDto> create(
            @Valid @RequestBody ProfileSubscriptionDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, principal.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ProfileSubscriptionDto> delete(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.deleteById(id, principal.getName()));
    }

    @DeleteMapping("/{id}/permanent")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ResponseEntity<ProfileSubscriptionDto> finalDelete(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(service.finalDeleteById(id));
    }
}

