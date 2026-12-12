package ru.MyCollection.App.controller;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.CreateProfileDto;
import ru.MyCollection.App.dto.ProfileDto;
import ru.MyCollection.App.repository.UploadedFileRepository;
import ru.MyCollection.App.repository.LocationRepository;
import java.security.Principal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.MyCollection.App.repository.UserRepository;
import ru.MyCollection.App.repository.ProfileRepository;
import ru.MyCollection.App.service.ProfileService;

@RestController
@Transactional
@RequiredArgsConstructor
@RequestMapping("/registration")
public class RegistrationController {
    private final ProfileService profileService;
    private final UserRepository users;
    private final ProfileRepository profiles;
    private final UploadedFileRepository files;
    private final LocationRepository locations;

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/profile")
    public ResponseEntity<ProfileDto> createProfile(
            @Valid @RequestBody CreateProfileDto profileToCreate,
            Principal principal
    ) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        var user = users.findByUsernameAndIsDeletedFalse(principal.getName())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (profiles.findFirstByOwnerIdAndIsDeletedFalseOrderByIdDesc(user.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Profile already exists");
        }
        var avatar = profileToCreate.getAvatarFileId() == null ? null :
                files.findByIdAndIsDeletedFalse(profileToCreate.getAvatarFileId())
                        .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()) &&
                                value.getUploader().getId().equals(user.getId()))
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid avatar file"));
        var cover = profileToCreate.getCoverFileId() == null ? null :
                files.findByIdAndIsDeletedFalse(profileToCreate.getCoverFileId())
                        .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()) &&
                                value.getUploader().getId().equals(user.getId()))
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid cover file"));
        var location = profileToCreate.getLocationId() == null ? null :
                locations.findById(profileToCreate.getLocationId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid location"));
        var profile = profileService.createProfile(new ProfileDto(
                null,
                user,
                profileToCreate.getPublicName(),
                cover,
                avatar,
                location,
                null,
                profileToCreate.getDescription(),
                null,
                null,
                null,
                0L
        ));
        return ResponseEntity.status(HttpStatus.CREATED).body(profile);
    }
}
