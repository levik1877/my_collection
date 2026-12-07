package ru.MyCollection.App.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.ProfileDto;
import ru.MyCollection.App.dto.UpdateProfileDto;
import ru.MyCollection.App.service.ProfileService;

import java.security.Principal;

@RestController
@RequiredArgsConstructor
@RequestMapping("/users")
public class ProfileController {
    private final ProfileService profileService;

    @org.springframework.web.bind.annotation.GetMapping("/{userId}/profile")
    public ResponseEntity<ru.MyCollection.App.dto.PublicProfileDto> publicProfile(
            @org.springframework.web.bind.annotation.PathVariable Long userId
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(profileService.getPublicProfile(userId));
    }

    @PreAuthorize("isAuthenticated()")
    @PatchMapping("/me")
    public ResponseEntity<ProfileDto> updateProfile(
            @Valid @RequestBody UpdateProfileDto profileToUpdate,
            Principal principal
    ) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return ResponseEntity.status(HttpStatus.OK)
                .body(profileService.updateMyProfile(principal.getName(), profileToUpdate));
    }
}
