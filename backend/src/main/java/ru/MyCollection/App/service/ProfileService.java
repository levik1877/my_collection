package ru.MyCollection.App.service;

import ru.MyCollection.App.dto.AuthorDto;
import ru.MyCollection.App.dto.PageDto;
import ru.MyCollection.App.dto.PublicProfileDto;
import ru.MyCollection.App.dto.SubscriptionProfileDto;
import ru.MyCollection.App.model.UploadedFileEntity;
import ru.MyCollection.App.model.UserEntity;

import java.nio.charset.StandardCharsets;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.util.UriUtils;

import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.MyCollection.App.dto.ProfileDto;
import ru.MyCollection.App.model.ProfileEntity;
import ru.MyCollection.App.repository.ProfileRepository;

import ru.MyCollection.App.dto.UpdateProfileDto;
import ru.MyCollection.App.model.entityEnums.FileCategory;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
@AllArgsConstructor
public class ProfileService {
    private final ProfileRepository repository;
    private final UserService userService;
    private final UploadedFileService uploadedFileService;
    private final LocationService locationService;
    private final CommunityService communityService;

    @Transactional(readOnly = true)
    public List<ProfileDto> findAllProfiles() {
        return repository.findAllByIsDeletedFalse().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ProfileDto getProfileById(Long id) {
        return toDto(getProfile(id));
    }

    @Transactional
    public ProfileDto createProfile(ProfileDto profileToCreate) {
        if (repository.findFirstByOwnerIdAndIsDeletedFalseOrderByIdDesc(profileToCreate.getOwner().getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Profile already exists");
        }
        var entityToSave = new ProfileEntity(
                null,
                userService.findById(profileToCreate.getOwner().getId())
                        .orElseThrow(() -> new EntityNotFoundException(
                                "Not found user by id = " + profileToCreate.getOwner()
                        )),
                profileToCreate.getPublicName(),
                profileToCreate.getAvatarFile() == null ? null :
                        uploadedFileService.findById(profileToCreate.getAvatarFile().getId())
                                .orElseThrow(() -> new EntityNotFoundException(
                                        "Not found file by id = " + profileToCreate.getAvatarFile()
                                )),
                profileToCreate.getCoverFile() == null ? null :
                        uploadedFileService.findById(profileToCreate.getCoverFile().getId())
                                .orElseThrow(() -> new EntityNotFoundException(
                                        "Not found file by id = " + profileToCreate.getCoverFile()
                                )),
                profileToCreate.getLocation() == null ? null :
                        locationService.findById(profileToCreate.getLocation().getId())
                                .orElseThrow(() -> new EntityNotFoundException(
                                        "Not found location by id = " + profileToCreate.getLocation()
                                )),
                0,
                profileToCreate.getDescription(),
                LocalDate.now(),
                false,
                communityService.createProfileCommunity(profileToCreate.getPublicName(), profileToCreate.getOwner().getId())
        );

        return toDto(repository.save(entityToSave));
    }

    @Transactional
    public ProfileDto updateProfileById(
            Long id,
            ProfileDto profileToUpdate
    ) {
        var profileEntity = getProfile(id);

        var profileToSave = new ProfileEntity(
                profileEntity.getId(),
                userService.findById(profileToUpdate.getOwner().getId())
                        .orElseThrow(() -> new EntityNotFoundException(
                                "Not found user by id = " + profileToUpdate.getOwner()
                        )),
                profileToUpdate.getPublicName(),
                profileToUpdate.getAvatarFile() == null ? null :
                        uploadedFileService.findById(profileToUpdate.getAvatarFile().getId())
                                .orElseThrow(() -> new EntityNotFoundException(
                                        "Not found file by id = " + profileToUpdate.getAvatarFile()
                                )),
                profileToUpdate.getCoverFile() == null ? null :
                        uploadedFileService.findById(profileToUpdate.getCoverFile().getId())
                                .orElseThrow(() -> new EntityNotFoundException(
                                        "Not found file by id = " + profileToUpdate.getCoverFile()
                                )),
                profileToUpdate.getLocation() == null ? null :
                        locationService.findById(profileToUpdate.getLocation().getId())
                                .orElseThrow(() -> new EntityNotFoundException(
                                        "Not found location by id = " + profileToUpdate.getLocation()
                                )),
                profileToUpdate.getReputation(),
                profileToUpdate.getDescription(),
                profileToUpdate.getUpdateAt(),
                profileToUpdate.getIsDeleted(),
                profileEntity.getCommunity(),
                profileEntity.getSubscriberCount()
        );

        return toDto(repository.save(profileToSave));
    }

    @Transactional
    public ProfileDto deleteProfileById(Long id) {
        var profileEntity = getProfile(id);
        profileEntity.setIsDeleted(true);
        return toDto(repository.save(profileEntity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ProfileDto finalDeleteProfileById(Long id) {
        var profileEntity = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        repository.delete(profileEntity);
        return toDto(profileEntity);
    }

    @Transactional
    public ProfileDto updateMyProfile(String username, UpdateProfileDto profileToUpdate) {
        var user = userService.findByUsername(username)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        var profileEntity = repository.findFirstByOwnerIdAndIsDeletedFalseOrderByIdDesc(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found"));
        var avatar = profileToUpdate.getAvatarFileId() == null ? profileEntity.getAvatarFile() :
                uploadedFileService.findById(profileToUpdate.getAvatarFileId())
                        .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()) &&
                                value.getUploader().getId().equals(user.getId()) &&
                                value.getType().getCategory() == FileCategory.IMAGE)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid avatar file"));
        var cover = profileToUpdate.getCoverFileId() == null ? profileEntity.getCoverFile() :
                uploadedFileService.findById(profileToUpdate.getCoverFileId())
                        .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()) &&
                                value.getUploader().getId().equals(user.getId()) &&
                                value.getType().getCategory() == FileCategory.IMAGE)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid cover file"));
        var location = profileToUpdate.getLocationId() == null ? profileEntity.getLocation() :
                locationService.findById(profileToUpdate.getLocationId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid location"));

        var profile = updateProfileById(profileEntity.getId(), new ProfileDto(
                profileEntity.getId(),
                user,
                profileToUpdate.getPublicName() == null ? profileEntity.getPublicName() : profileToUpdate.getPublicName(),
                cover,
                avatar,
                location,
                profileEntity.getReputation(),
                profileToUpdate.getDescription() == null ? profileEntity.getDescription() : profileToUpdate.getDescription(),
                LocalDate.now(),
                profileEntity.getIsDeleted(),
                profileEntity.getCommunity().getId(),
                profileEntity.getSubscriberCount()
        ));

        return profile;
    }

    @Transactional(readOnly = true)
    public PublicProfileDto getPublicProfile(Long userId) {
        var user = userService.findById(userId)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        var profile = repository.findFirstByOwnerIdAndIsDeletedFalseOrderByIdDesc(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found"));
        return new PublicProfileDto(
                user.getId(), user.getUsername(), profile.getPublicName(), profile.getDescription(),
                mediaUrl(profile.getAvatarFile()), mediaUrl(profile.getCoverFile()),
                profile.getCommunity() == null ? null : profile.getCommunity().getId(),
                profile.getReputation(),
                (profile.getLocation() == null || Boolean.TRUE.equals(profile.getLocation().getIsDeleted())) ? null : profile.getLocation().getCountry().getName(),
                (profile.getLocation() == null || Boolean.TRUE.equals(profile.getLocation().getIsDeleted())) ? null : profile.getLocation().getCity().getName(),
                profile.getSubscriberCount(), profile.getId()
        );
    }

    public SubscriptionProfileDto getSubscriptionProfile(ProfileEntity profile) {
        return new SubscriptionProfileDto(profile.getOwner().getId(), profile.getPublicName(),
                profile.getOwner().getUsername(), mediaUrl(profile.getAvatarFile()));
    }

    @Transactional(readOnly = true)
    public AuthorDto getAuthor(UserEntity user) {
        var profile = repository.findFirstByOwnerIdAndIsDeletedFalseOrderByIdDesc(user.getId()).orElse(null);
        return new AuthorDto(
                user.getId(), user.getUsername(), profile == null ? user.getUsername() : profile.getPublicName(),
                profile == null ? null : mediaUrl(profile.getAvatarFile())
        );
    }

    @Transactional(readOnly = true)
    public PageDto<PublicProfileDto> searchPublic(String search, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new IllegalArgumentException("Invalid pagination");
        var result = repository.searchPublic(search == null ? "" : search.trim(), PageRequest.of(page, size));
        return new PageDto<>(result.getContent().stream()
                .map(p -> getPublicProfile(p.getOwner().getId())).toList(), page, size, result.hasNext());
    }

    public void changeSubscriberCount(Long profileId, long delta) {
        repository.changeSubscriberCount(profileId, delta);
    }

    private String mediaUrl(UploadedFileEntity file) {
        return file == null || Boolean.TRUE.equals(file.getIsDeleted()) ? null :
                "/api/media/" + UriUtils.encodePathSegment(
                        file.getUri(), StandardCharsets.UTF_8);
    }

    private ProfileEntity getProfile(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id can't be null");
        }
        return repository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Not found profile by id = " + id
                ));
    }

    private ProfileDto toDto(ProfileEntity profile) {
        return new ProfileDto(
                profile.getId(),
                profile.getOwner(),
                profile.getPublicName(),
                profile.getCoverFile(),
                profile.getAvatarFile(),
                (profile.getLocation() == null || Boolean.TRUE.equals(profile.getLocation().getIsDeleted())) ? null : profile.getLocation(),
                profile.getReputation(),
                profile.getDescription(),
                profile.getUpdateAt(),
                profile.getIsDeleted(),
                profile.getCommunity().getId(),
                profile.getSubscriberCount()
        );
    }
}
