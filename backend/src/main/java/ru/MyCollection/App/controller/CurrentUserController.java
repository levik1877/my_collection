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
import ru.MyCollection.App.service.UserService;

import java.security.Principal;

@RestController
@RequiredArgsConstructor
public class CurrentUserController {
    private final UserRepository users;
    private final ProfileRepository profiles;
    private final UserService userService;

    public record ProfileResponse(Long id, Long ownerId, String publicName, String description,
                                  Integer reputation, Long avatarFileId, Long coverFileId,
                                  String avatarFilename, String coverFilename,
                                  Long locationId, String country, String city) {
        static ProfileResponse from(ProfileEntity profile) {
            var avatar = profile.getAvatarFile();
            var cover = profile.getCoverFile();
            var location = profile.getLocation();
            return new ProfileResponse(profile.getId(), profile.getOwner().getId(), profile.getPublicName(),
                    profile.getDescription(), profile.getReputation(),
                    avatar == null ? null : avatar.getId(), cover == null ? null : cover.getId(),
                    avatar == null || Boolean.TRUE.equals(avatar.getIsDeleted()) ? null : avatar.getUri(),
                    cover == null || Boolean.TRUE.equals(cover.getIsDeleted()) ? null : cover.getUri(),
                    location == null ? null : location.getId(),
                    location == null ? null : location.getCountry().getName(),
                    location == null ? null : location.getCity().getName());
        }
    }
    public record AccountResponse(UserDto user, ProfileResponse profile) {}

    @GetMapping("/user/me")
    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public AccountResponse currentUser(Principal principal) {
        var user = users.findByUsername(principal.getName())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        var profile = profiles.findFirstByOwnerIdAndIsDeletedFalseOrderByIdDesc(user.getId())
                .map(ProfileResponse::from).orElse(null);
        return new AccountResponse(userService.toDto(user), profile);
    }
}
