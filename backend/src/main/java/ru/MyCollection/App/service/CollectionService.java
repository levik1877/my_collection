package ru.MyCollection.App.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.MyCollection.App.dto.CollectionDto;
import ru.MyCollection.App.model.CollectionEntity;
import ru.MyCollection.App.model.TagEntity;
import ru.MyCollection.App.model.entityEnums.CollectionStatus;
import ru.MyCollection.App.model.entityEnums.VisibilityStatus;
import ru.MyCollection.App.model.entityEnums.FileCategory;
import ru.MyCollection.App.repository.CollectionRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
@AllArgsConstructor
public class CollectionService {
    private final CollectionRepository repository;
    private final UserService userService;
    private final UploadedFileService uploadedFileService;
    private final TagService tagService;

    @Transactional(readOnly = true)
    public List<CollectionDto> findAllCollections() {
        return repository.findAll().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public Optional<CollectionEntity> findById(Long id) {
        return repository.findById(id);
    }

    @Transactional(readOnly = true)
    public CollectionDto getCollectionById(Long id) {
        return toDto(getCollection(id));
    }

    @Transactional
    public CollectionDto createCollection(CollectionDto collectionToCreate) {
        var owner = userService.findById(collectionToCreate.getOwner().getId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        var cover = collectionToCreate.getCoverFile() == null ? null :
                uploadedFileService.findById(collectionToCreate.getCoverFile().getId())
                        .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()) &&
                                value.getType().getCategory() == FileCategory.IMAGE)
                        .orElseThrow(() -> new IllegalArgumentException("Invalid cover file"));
        var tags = collectionToCreate.getTags() == null ? new ArrayList<TagEntity>() :
                collectionToCreate.getTags().stream().map(value -> {
                    if (value == null || value.getId() == null) {
                        throw new IllegalArgumentException("Invalid tags ID");
                    }
                    return tagService.findById(value.getId())
                            .filter(entity -> !Boolean.TRUE.equals(entity.getIsDeleted()))
                            .orElseThrow(() -> new IllegalArgumentException("Unknown or deleted tags"));
                }).distinct().collect(Collectors.toCollection(ArrayList::new));

        var entityToSave = new CollectionEntity(
                null,
                owner,
                collectionToCreate.getName(),
                collectionToCreate.getDescription(),
                cover,
                collectionToCreate.getVisibility() == null ? VisibilityStatus.PUBLIC : collectionToCreate.getVisibility(),
                collectionToCreate.getStatus() == null ? CollectionStatus.PENDING : collectionToCreate.getStatus(),
                LocalDate.now(),
                null,
                tags,
                false
        );
        return toDto(repository.save(entityToSave));
    }

    @Transactional
    public CollectionDto updateCollectionById(Long id, CollectionDto collectionToUpdate) {
        var collectionEntity = getCollection(id);
        var owner = userService.findById(collectionToUpdate.getOwner().getId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        var cover = collectionToUpdate.getCoverFile() == null ? null :
                uploadedFileService.findById(collectionToUpdate.getCoverFile().getId())
                        .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()) &&
                                value.getType().getCategory() == FileCategory.IMAGE)
                        .orElseThrow(() -> new IllegalArgumentException("Invalid cover file"));
        var tags = collectionToUpdate.getTags() == null ? collectionEntity.getTags() :
                collectionToUpdate.getTags().stream().map(value -> {
                    if (value == null || value.getId() == null) {
                        throw new IllegalArgumentException("Invalid tags ID");
                    }
                    return tagService.findById(value.getId())
                            .filter(entity -> !Boolean.TRUE.equals(entity.getIsDeleted()))
                            .orElseThrow(() -> new IllegalArgumentException("Unknown or deleted tags"));
                }).distinct().collect(Collectors.toCollection(ArrayList::new));

        var entityToSave = new CollectionEntity(
                collectionEntity.getId(),
                owner,
                collectionToUpdate.getName(),
                collectionToUpdate.getDescription(),
                cover,
                collectionToUpdate.getVisibility() == null ? collectionEntity.getVisibility() : collectionToUpdate.getVisibility(),
                collectionToUpdate.getStatus() == null ? collectionEntity.getStatus() : collectionToUpdate.getStatus(),
                collectionEntity.getCreatedAt(),
                LocalDate.now(),
                tags,
                collectionToUpdate.getIsDeleted() == null ? collectionEntity.getIsDeleted() : collectionToUpdate.getIsDeleted()
        );
        return toDto(repository.save(entityToSave));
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
        var entity = getCollection(id);
        var result = toDto(entity);
        repository.delete(entity);
        return result;
    }

    private CollectionEntity getCollection(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id can't be null");
        }
        return repository.findById(id)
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
                entity.getIsDeleted()
        );
    }
}

