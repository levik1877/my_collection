package ru.MyCollection.App.service;

import ru.MyCollection.App.dto.TagDto;

import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.CommunityDto;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.*;
import ru.MyCollection.App.repository.CommunityRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.ArrayList;

@Service
@Transactional
@AllArgsConstructor
public class CommunityService {
    private final CommunityRepository repository;
    private final UserService userService;
    private final TagService tagService;
    private final UploadedFileService uploadedFileService;

    @Transactional(readOnly = true)
    public Optional<CommunityEntity> findById(Long id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }

    public CommunityEntity createProfileCommunity(String publicName, Long ownerId) {
        return repository.save(new CommunityEntity(
                null, publicName, null, false, CommunityType.PERSONAL, ownerId
        ));
    }

    @Transactional(readOnly = true)
    public List<CommunityDto> findAll(String username, Long tagId) {
        return repository.findAllByIsDeletedFalse().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .filter(c -> tagId == null || c.getTags().stream().anyMatch(t -> tagId.equals(t.getId()) && !Boolean.TRUE.equals(t.getIsDeleted())))
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public CommunityDto getById(Long id, String username) {
        return toDto(getEntity(id));
    }

    @PreAuthorize("isAuthenticated()")
    public CommunityDto create(CommunityDto request, String username) {
        var user = userService.getActiveUser(username);
        var entityToSave = new CommunityEntity(
                null, request.getName(), request.getDescription(), false, CommunityType.COMMUNITY, user.getId()
        );
        entityToSave.setTags(request.getTags() == null ? entityToSave.getTags() : tagService.getActiveTags(request.getTags().stream().map(t -> {
            if (t == null || t.getId() == null) throw new IllegalArgumentException("Tag ID is required");
            return t.getId();
        }).collect(Collectors.toSet())));
        if (request.getAvatarFileId() != null) entityToSave.setAvatarFile(uploadedFileService.getImageForOwner(request.getAvatarFileId(), user.getId()));
        return toDto(repository.save(entityToSave));
    }

    @PreAuthorize("isAuthenticated()")
    public CommunityDto updateById(Long id, CommunityDto request, String username) {
        var user = userService.getActiveUser(username);
        var entity = getEntity(id);
        if (!isStaff(user) && !user.getId().equals(entity.getOwnerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        var entityToSave = new CommunityEntity(
                entity.getId(), request.getName(), request.getDescription(), entity.getIsDeleted(), entity.getType(), entity.getOwnerId(), entity.getTags(), entity.getAvatarFile()
        );
        entityToSave.setTags(request.getTags() == null ? entityToSave.getTags() : tagService.getActiveTags(request.getTags().stream().map(t -> {
            if (t == null || t.getId() == null) throw new IllegalArgumentException("Tag ID is required");
            return t.getId();
        }).collect(Collectors.toSet())));
        if (request.getAvatarFileId() != null) entityToSave.setAvatarFile(uploadedFileService.getImageForOwner(request.getAvatarFileId(), user.getId()));
        return toDto(repository.save(entityToSave));
    }

    @PreAuthorize("isAuthenticated()")
    public CommunityDto deleteById(Long id, String username) {
        var user = userService.getActiveUser(username);
        var entity = getEntity(id);
        if (!isStaff(user) && !user.getId().equals(entity.getOwnerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        entity.setIsDeleted(true);
        return toDto(repository.save(entity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public CommunityDto finalDeleteById(Long id) {
        var entity = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var result = toDto(entity);
        try {
            repository.delete(entity);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Record is still referenced", exception);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public CommunityEntity getWritable(Long id, Long authorId) {
        var community = getEntity(id);
        if (community.getType() == CommunityType.PERSONAL && !authorId.equals(community.getOwnerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can publish on a personal wall");
        }
        return community;
    }

    private CommunityEntity getEntity(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID is required");
        }
        return repository.findByIdAndIsDeletedFalse(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Community not found"));
    }

    private boolean isStaff(UserEntity user) {
        return user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> !Boolean.TRUE.equals(role.getIsDeleted()) &&
                        ("ROLE_ADMIN".equals(role.getName()) || "ROLE_MODERATOR".equals(role.getName())));
    }

    public CommunityDto toDto(CommunityEntity entity) {
        return new CommunityDto(
                entity.getId(),
                entity.getName(),
                entity.getDescription(),
                entity.getIsDeleted(),
                entity.getType(),
                entity.getOwnerId(),
                entity.getTags() == null ? List.of() : entity.getTags().stream().filter(t -> !Boolean.TRUE.equals(t.getIsDeleted())).map(t -> new TagDto(t.getId(), t.getName(), false)).toList(),
                entity.getAvatarFile() == null ? null : entity.getAvatarFile().getId(),
                entity.getAvatarFile() == null || Boolean.TRUE.equals(entity.getAvatarFile().getIsDeleted()) ? null : "/api/media/" + entity.getAvatarFile().getUri()
        );
    }
}

