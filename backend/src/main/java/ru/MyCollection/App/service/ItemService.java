package ru.MyCollection.App.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.MyCollection.App.dto.ItemDto;
import ru.MyCollection.App.model.ItemEntity;
import ru.MyCollection.App.model.TagEntity;
import ru.MyCollection.App.model.UploadedFileEntity;
import ru.MyCollection.App.model.entityEnums.ItemStatus;
import ru.MyCollection.App.model.entityEnums.VisibilityStatus;
import ru.MyCollection.App.model.entityEnums.FileCategory;
import ru.MyCollection.App.repository.ItemRepository;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
@AllArgsConstructor
public class ItemService {
    private final ItemRepository repository;
    private final UserService userService;
    private final UploadedFileService uploadedFileService;
    private final TagService tagService;
    private final CollectionService collectionService;

    @Transactional(readOnly = true)
    public List<ItemDto> findAllItems() {
        return repository.findAll().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public Optional<ItemEntity> findById(Long id) {
        return repository.findById(id);
    }

    @Transactional(readOnly = true)
    public ItemDto getItemById(Long id) {
        return toDto(getItem(id));
    }

    @Transactional
    public ItemDto createItem(ItemDto itemToCreate) {
        var owner = userService.findById(itemToCreate.getOwner().getId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        var collection = collectionService.findById(itemToCreate.getCollection().getId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new EntityNotFoundException("Collection not found"));
        if (!collection.getOwner().getId().equals(owner.getId())) {
            throw new IllegalArgumentException("Item and collection must have the same owner");
        }
        var tags = itemToCreate.getTags() == null ? new ArrayList<TagEntity>() :
                itemToCreate.getTags().stream().map(value -> {
                    if (value == null || value.getId() == null) {
                        throw new IllegalArgumentException("Invalid tags ID");
                    }
                    return tagService.findById(value.getId())
                            .filter(entity -> !Boolean.TRUE.equals(entity.getIsDeleted()))
                            .orElseThrow(() -> new IllegalArgumentException("Unknown or deleted tags"));
                }).distinct().collect(Collectors.toCollection(ArrayList::new));
        var images = itemToCreate.getImages() == null ? new ArrayList<UploadedFileEntity>() :
                itemToCreate.getImages().stream().map(value -> {
                    if (value == null || value.getId() == null) {
                        throw new IllegalArgumentException("Invalid images ID");
                    }
                    return uploadedFileService.findById(value.getId())
                            .filter(entity -> !Boolean.TRUE.equals(entity.getIsDeleted()) &&
                                    entity.getType().getCategory() == FileCategory.IMAGE)
                            .orElseThrow(() -> new IllegalArgumentException("Unknown or deleted images"));
                }).distinct().collect(Collectors.toCollection(ArrayList::new));

        var entityToSave = new ItemEntity(
                null,
                collection,
                owner,
                itemToCreate.getName(),
                itemToCreate.getDescription(),
                itemToCreate.getVisibility() == null ? VisibilityStatus.PUBLIC : itemToCreate.getVisibility(),
                itemToCreate.getStatus() == null ? ItemStatus.PENDING : itemToCreate.getStatus(),
                OffsetDateTime.now(),
                null,
                tags,
                images,
                false
        );
        return toDto(repository.save(entityToSave));
    }

    @Transactional
    public ItemDto updateItemById(Long id, ItemDto itemToUpdate) {
        var itemEntity = getItem(id);
        var owner = userService.findById(itemToUpdate.getOwner().getId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        var collection = collectionService.findById(itemToUpdate.getCollection().getId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new EntityNotFoundException("Collection not found"));
        if (!collection.getOwner().getId().equals(owner.getId())) {
            throw new IllegalArgumentException("Item and collection must have the same owner");
        }
        var tags = itemToUpdate.getTags() == null ? itemEntity.getTags() :
                itemToUpdate.getTags().stream().map(value -> {
                    if (value == null || value.getId() == null) {
                        throw new IllegalArgumentException("Invalid tags ID");
                    }
                    return tagService.findById(value.getId())
                            .filter(entity -> !Boolean.TRUE.equals(entity.getIsDeleted()))
                            .orElseThrow(() -> new IllegalArgumentException("Unknown or deleted tags"));
                }).distinct().collect(Collectors.toCollection(ArrayList::new));
        var images = itemToUpdate.getImages() == null ? itemEntity.getImages() :
                itemToUpdate.getImages().stream().map(value -> {
                    if (value == null || value.getId() == null) {
                        throw new IllegalArgumentException("Invalid images ID");
                    }
                    return uploadedFileService.findById(value.getId())
                            .filter(entity -> !Boolean.TRUE.equals(entity.getIsDeleted()) &&
                                    entity.getType().getCategory() == FileCategory.IMAGE)
                            .orElseThrow(() -> new IllegalArgumentException("Unknown or deleted images"));
                }).distinct().collect(Collectors.toCollection(ArrayList::new));

        var entityToSave = new ItemEntity(
                itemEntity.getId(),
                collection,
                owner,
                itemToUpdate.getName(),
                itemToUpdate.getDescription(),
                itemToUpdate.getVisibility() == null ? itemEntity.getVisibility() : itemToUpdate.getVisibility(),
                itemToUpdate.getStatus() == null ? itemEntity.getStatus() : itemToUpdate.getStatus(),
                itemEntity.getCreatedAt(),
                OffsetDateTime.now(),
                tags,
                images,
                itemToUpdate.getIsDeleted() == null ? itemEntity.getIsDeleted() : itemToUpdate.getIsDeleted()
        );
        return toDto(repository.save(entityToSave));
    }

    @Transactional
    public ItemDto deleteItemById(Long id) {
        var entity = getItem(id);
        entity.setIsDeleted(true);
        entity.setUpdatedAt(OffsetDateTime.now());
        return toDto(repository.save(entity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ItemDto finalDeleteItemById(Long id) {
        var entity = getItem(id);
        var result = toDto(entity);
        repository.delete(entity);
        return result;
    }

    private ItemEntity getItem(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id can't be null");
        }
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Not found item by id = " + id));
    }

    private ItemDto toDto(ItemEntity entity) {
        return new ItemDto(
                entity.getId(),
                entity.getCollectionId(),
                entity.getUser(),
                entity.getName(),
                entity.getDescription(),
                entity.getVisibility(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getTags() == null ? List.of() : new ArrayList<>(entity.getTags()),
                entity.getImages() == null ? List.of() : new ArrayList<>(entity.getImages()),
                entity.getIsDeleted()
        );
    }
}

