package ru.MyCollection.App.service;

import ru.MyCollection.App.dto.*;
import ru.MyCollection.App.model.UserEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.MyCollection.App.dto.CollectionDto;
import ru.MyCollection.App.model.CollectionEntity;
import ru.MyCollection.App.model.entityEnums.CollectionStatus;
import ru.MyCollection.App.model.entityEnums.VisibilityStatus;
import ru.MyCollection.App.repository.CollectionRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
@AllArgsConstructor
public class CollectionService {
    private final CollectionRepository repository;
    private final ReputationService reputationService;
    private final UserService userService;
    private final UploadedFileService uploadedFileService;
    private final TagService tagService;

    @Transactional(readOnly = true)
    public List<CollectionDto> findAllCollections() {
        return repository.findAllByIsDeletedFalse().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public Optional<CollectionEntity> findById(Long id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }

    @Transactional(readOnly = true)
    public CollectionDto getCollectionById(Long id) {
        return toDto(getCollection(id));
    }


    @Transactional
    public CollectionDto deleteCollectionById(Long id) {
        var entity = getCollection(id);
        entity.setIsDeleted(true);
        entity.setUpdatedAt(LocalDate.now());
        return toDto(repository.save(entity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public CollectionDto finalDeleteCollectionById(Long id) {
        var entity = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var result = toDto(entity);
        repository.delete(entity);
        return result;
    }

    private CollectionEntity getCollection(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id can't be null");
        }
        return repository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException("Not found collection by id = " + id));
    }

    private CollectionDto toDto(CollectionEntity entity) {
        return new CollectionDto(
                entity.getId(),
                entity.getOwner(),
                entity.getName(),
                entity.getDescription(),
                entity.getCoverFile(),
                entity.getVisibility(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getTags() == null ? List.of() : new ArrayList<>(entity.getTags()),
                entity.getLikeCount(),
                entity.getIsDeleted()
        );
    }

    @Transactional(readOnly = true)
    public List<CatalogResponseDto> findPublicCollections(Long ownerId) {
        return findAllCollections().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .filter(value -> !Boolean.TRUE.equals(value.getOwner().getIsDeleted()))
                .filter(value -> ownerId == null || value.getOwner().getId().equals(ownerId))
                .filter(value -> canRead(value, null))
                .map(this::toResponseDto).toList();
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<CatalogResponseDto> findMyCollections(String username) {
        var owner = userService.getActiveUser(username);
        return findAllCollections().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .filter(value -> value.getOwner().getId().equals(owner.getId()))
                .map(this::toResponseDto).toList();
    }

    @Transactional(readOnly = true)
    public CollectionDto getActiveCollection(Long id) {
        findById(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()) &&
                        !Boolean.TRUE.equals(value.getOwner().getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection not found"));
        return getCollectionById(id);
    }

    public boolean canRead(CollectionDto collection, UserEntity viewer) {
        return viewer != null && collection.getOwner().getId().equals(viewer.getId()) ||
                collection.getVisibility() == VisibilityStatus.PUBLIC &&
                        (collection.getStatus() == CollectionStatus.PENDING || collection.getStatus() == CollectionStatus.APPROVED);
    }

    public CatalogResponseDto createCollection(String username, CollectionRequestDto request) {
        var owner = userService.getActiveUser(username);
        if (request.getName() == null || request.getName().isBlank()) {
            throw new IllegalArgumentException("Name is required");
        }
        var collectionToCreate = new CollectionDto(
                null, owner, request.getName(), request.getDescription(),
                request.getCoverFileId() == null ? null : uploadedFileService.getImageForOwner(request.getCoverFileId(), owner.getId()),
                request.getVisibility(), request.getStatus(), null, null,
                tagService.getActiveTags(request.getTagIds()), 0L, false
        );
        var entityToSave = new CollectionEntity(
                collectionToCreate.getId(),
                collectionToCreate.getOwner(),
                collectionToCreate.getName(),
                collectionToCreate.getDescription(),
                collectionToCreate.getCoverFile(),
                collectionToCreate.getVisibility() == null ? VisibilityStatus.PUBLIC : collectionToCreate.getVisibility(),
                collectionToCreate.getStatus() == null ? CollectionStatus.PENDING : collectionToCreate.getStatus(),
                LocalDate.now(),
                null,
                collectionToCreate.getTags(),
                collectionToCreate.getLikeCount(),
                collectionToCreate.getIsDeleted()
        );
        return toResponseDto(toDto(repository.save(entityToSave)));
    }

    public CatalogResponseDto updateCollection(Long id, String username, CollectionRequestDto request) {
        repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found"));
        var owner = userService.getActiveUser(username);
        var collection = getActiveCollection(id);
        if (!collection.getOwner().getId().equals(owner.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can edit this collection");
        }
        var collectionToUpdate = new CollectionDto(
                collection.getId(), owner,
                request.getName() == null ? collection.getName() : request.getName(),
                request.getDescription() == null ? collection.getDescription() : request.getDescription(),
                request.getCoverFileId() == null ? collection.getCoverFile() : uploadedFileService.getImageForOwner(request.getCoverFileId(), owner.getId()),
                request.getVisibility() == null ? collection.getVisibility() : request.getVisibility(),
                request.getStatus() == null ? collection.getStatus() : request.getStatus(),
                collection.getCreatedAt(), collection.getUpdatedAt(),
                request.getTagIds() == null ? collection.getTags() : tagService.getActiveTags(request.getTagIds()),
                collection.getLikeCount(), collection.getIsDeleted()
        );
        var entityToSave = new CollectionEntity(
                collectionToUpdate.getId(),
                collectionToUpdate.getOwner(),
                collectionToUpdate.getName(),
                collectionToUpdate.getDescription(),
                collectionToUpdate.getCoverFile(),
                collectionToUpdate.getVisibility() == null ? VisibilityStatus.PUBLIC : collectionToUpdate.getVisibility(),
                collectionToUpdate.getStatus() == null ? CollectionStatus.PENDING : collectionToUpdate.getStatus(),
                collectionToUpdate.getCreatedAt(),
                LocalDate.now(),
                collectionToUpdate.getTags(),
                collectionToUpdate.getLikeCount(),
                collectionToUpdate.getIsDeleted()
        );
        return toResponseDto(toDto(repository.save(entityToSave)));
    }

    public void deleteCollection(Long id, String username) {
        var owner = userService.getActiveUser(username);
        var collection = getActiveCollection(id);
        if (!collection.getOwner().getId().equals(owner.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can delete this collection");
        }
        deleteCollectionById(id);
    }

    private CatalogResponseDto toResponseDto(CollectionDto collection) {
        var cover = collection.getCoverFile();
        return new CatalogResponseDto(
                collection.getId(), collection.getOwner().getId(), null,
                collection.getName(), collection.getDescription(),
                collection.getVisibility().name(), collection.getStatus().name(),
                cover == null || Boolean.TRUE.equals(cover.getIsDeleted()) ? null : cover.getId(),
                cover == null || Boolean.TRUE.equals(cover.getIsDeleted()) ? null : cover.getUri(),
                collection.getTags().stream().filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                        .map(value -> new TagDto(value.getId(), value.getName(), false)).toList(),
                List.of(), collection.getLikeCount()
        );
    }
    @Transactional
    public LikeCountDto addLike(Long id, String username) {
        var viewer = userService.getActiveUser(username);
        var entity = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found"));
        if (Boolean.TRUE.equals(entity.getIsDeleted()) || Boolean.TRUE.equals(entity.getOwner().getIsDeleted()) ||
                !canRead(toDto(entity), viewer)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection not found");
        }
        var count = entity.getLikeCount() == null ? 0L : entity.getLikeCount();
        entity.setLikeCount(Math.addExact(count, 1L));
        if (!entity.getOwner().getId().equals(viewer.getId())) {
            reputationService.change(entity.getOwner().getId(), 10);
        }
        repository.save(entity);
        return new LikeCountDto(entity.getId(), entity.getLikeCount());
    }

    @Transactional
    public LikeCountDto removeLike(Long id, String username) {
        var viewer = userService.getActiveUser(username);
        var entity = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found"));
        if (Boolean.TRUE.equals(entity.getIsDeleted()) || Boolean.TRUE.equals(entity.getOwner().getIsDeleted()) ||
                !canRead(toDto(entity), viewer)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection not found");
        }
        var count = entity.getLikeCount() == null ? 0L : entity.getLikeCount();
        entity.setLikeCount(Math.max(0L, count - 1L));
        if (count > 0 && !entity.getOwner().getId().equals(viewer.getId())) {
            reputationService.change(entity.getOwner().getId(), -10);
        }
        repository.save(entity);
        return new LikeCountDto(entity.getId(), entity.getLikeCount());
    }

    @Transactional(readOnly = true)
    public CatalogResponseDto getVisibleCollectionById(Long id, String username) {
        var viewer = username == null ? null : userService.getActiveUser(username);
        var collection = getActiveCollection(id);
        if (!canRead(collection, viewer)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection not found");
        }
        return toResponseDto(collection);
    }
}
