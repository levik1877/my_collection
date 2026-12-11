package ru.MyCollection.App.controller;

import ru.MyCollection.App.dto.PageDto;
import ru.MyCollection.App.dto.PublicProfileDto;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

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

    @GetMapping("/profiles")
    public ResponseEntity<PageDto<PublicProfileDto>> profiles(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.status(HttpStatus.OK).body(profileService.searchPublic(search, page, size));
    }


    @GetMapping("/{userId}/profile")
    public ResponseEntity<PublicProfileDto> publicProfile(
            @PathVariable Long userId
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
