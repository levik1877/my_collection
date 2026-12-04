package ru.MyCollection.App.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.UserDto;
import ru.MyCollection.App.model.ProfileEntity;
import ru.MyCollection.App.repository.ProfileRepository;
import ru.MyCollection.App.repository.UserRepository;
import ru.MyCollection.App.service.ProfileService;
import org.springframework.http.ResponseEntity;
import ru.MyCollection.App.dto.ProfileDto;

import java.security.Principal;

@RestController
@RequiredArgsConstructor
public class CurrentUserController {
    private final UserRepository users;
    private final ProfileRepository profiles;
    private final ProfileService profileService;

    @GetMapping("/user/me")
    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public ResponseEntity<ProfileDto> currentUser(Principal principal) {
        var user = users.findByUsername(principal.getName())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        var profile = profiles.findFirstByOwnerIdAndIsDeletedFalseOrderByIdDesc(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found"));
        return ResponseEntity.status(HttpStatus.OK).body(profileService.getProfileById(profile.getId()));
    }
}
