package ru.MyCollection.App.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.MyCollection.App.dto.ProfileDto;
import ru.MyCollection.App.model.ProfileEntity;
import ru.MyCollection.App.repository.ProfileRepository;

import ru.MyCollection.App.dto.ProfileResponseDto;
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

    @Transactional(readOnly = true)
    public List<ProfileDto> findAllProfiles() {
        return repository.findAll().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ProfileDto getProfileById(Long id) {
        return toDto(getProfile(id));
    }

    @Transactional
    public ProfileDto createProfile(ProfileDto profileToCreate) {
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
                false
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
                profileToUpdate.getIsDeleted()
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
        var profileEntity = getProfile(id);
        repository.delete(profileEntity);
        return toDto(profileEntity);
    }

    @Transactional
    public ProfileResponseDto updateMyProfile(String username, UpdateProfileDto profileToUpdate) {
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
                profileEntity.getIsDeleted()
        ));

        return new ProfileResponseDto(
                profile.getId(), user.getId(), profile.getPublicName(), profile.getDescription(),
                profile.getReputation(), avatar == null ? null : avatar.getId(),
                cover == null ? null : cover.getId(), avatar == null ? null : avatar.getUri(),
                cover == null ? null : cover.getUri(), location == null ? null : location.getId(),
                location == null ? null : location.getCountry().getName(),
                location == null ? null : location.getCity().getName()
        );
    }

    private ProfileEntity getProfile(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id can't be null");
        }
        return repository.findById(id)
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
                profile.getLocation() == null ? null : profile.getLocation(),
                profile.getReputation(),
                profile.getDescription(),
                profile.getUpdateAt(),
                profile.getIsDeleted()
        );
    }
}
