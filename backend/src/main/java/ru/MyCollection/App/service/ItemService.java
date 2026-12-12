package ru.MyCollection.App.service;

import java.util.stream.Collectors;

import ru.MyCollection.App.dto.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.MyCollection.App.dto.ItemDto;
import ru.MyCollection.App.model.ItemEntity;
import ru.MyCollection.App.model.UploadedFileEntity;
import ru.MyCollection.App.model.entityEnums.ItemStatus;
import ru.MyCollection.App.model.entityEnums.VisibilityStatus;
import ru.MyCollection.App.repository.ItemRepository;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
@AllArgsConstructor
public class ItemService {
    private final ItemRepository repository;
    private final ReputationService reputationService;
    private final UserService userService;
    private final UploadedFileService uploadedFileService;
    private final TagService tagService;
    private final CollectionService collectionService;

    @Transactional(readOnly = true)
    public List<ItemDto> findAllItems() {
        return repository.findAllByIsDeletedFalse().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<CatalogResponseDto> findPublicItems(Long ownerId) {
        var publicCollectionIds = collectionService.findPublicCollections(null).stream()
                .map(CatalogResponseDto::getId).collect(Collectors.toSet());
        return findAllItems().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .filter(value -> !Boolean.TRUE.equals(value.getUser().getIsDeleted()))
                .filter(value -> ownerId == null || value.getUser().getId().equals(ownerId))
                .filter(value -> publicCollectionIds.contains(value.getCollectionId().getId()))
                .filter(value -> value.getVisibility() == VisibilityStatus.PUBLIC)
                .map(this::toResponseDto).toList();
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<CatalogResponseDto> findMyItems(String username) {
        var owner = userService.getActiveUser(username);
        return findAllItems().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .filter(value -> value.getUser().getId().equals(owner.getId()))
                .filter(value -> !Boolean.TRUE.equals(value.getCollectionId().getIsDeleted()))
                .filter(value -> !Boolean.TRUE.equals(value.getCollectionId().getOwner().getIsDeleted()))
                .map(this::toResponseDto).toList();
    }

    @Transactional(readOnly = true)
    public Optional<ItemEntity> findById(Long id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }

    @Transactional(readOnly = true)
    public ItemDto getItemById(Long id) {
        return toDto(getItem(id));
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
        var entity = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var result = toDto(entity);
        repository.delete(entity);
        return result;
    }

    @Transactional(readOnly = true)
    public CatalogResponseDto getVisibleItemById(Long id, String username) {
        var viewer = username == null ? null : userService.getActiveUser(username);
        var item = repository.findByIdAndIsDeletedFalse(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()) &&
                        !Boolean.TRUE.equals(value.getUser().getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found"));
        var collection = collectionService.getActiveCollection(item.getCollectionId().getId());
        if (!collectionService.canRead(collection, viewer) ||
                !(viewer != null && item.getUser().getId().equals(viewer.getId()) ||
                        item.getVisibility() == VisibilityStatus.PUBLIC)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found");
        }
        return toResponseDto(toDto(item));
    }

    private ItemEntity getItem(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id can't be null");
        }
        return repository.findByIdAndIsDeletedFalse(id)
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
                entity.getLikeCount(),
                entity.getIsDeleted()
        );
    }

    @Transactional(readOnly = true)
    public List<CatalogResponseDto> findCollectionItems(Long collectionId, String username) {
        var viewer = username == null ? null : userService.getActiveUser(username);
        var collection = collectionService.getActiveCollection(collectionId);
        if (!collectionService.canRead(collection, viewer)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection not found");
        }
        return findAllItems().stream()
                .filter(value -> value.getCollectionId().getId().equals(collectionId))
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .filter(value -> !Boolean.TRUE.equals(value.getUser().getIsDeleted()))
                .filter(value -> viewer != null && value.getUser().getId().equals(viewer.getId()) ||
                        value.getVisibility() == VisibilityStatus.PUBLIC)
                .map(this::toResponseDto).toList();
    }

    public CatalogResponseDto createItem(String username, ItemRequestDto request) {
        var owner = userService.getActiveUser(username);
        if (request.getName() == null || request.getName().isBlank() || request.getCollectionId() == null) {
            throw new IllegalArgumentException("Name and collectionId are required");
        }
        var collection = collectionService.findById(request.getCollectionId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection not found"));
        if (!collection.getOwner().getId().equals(owner.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Collection belongs to another user");
        }
        var images = new ArrayList<UploadedFileEntity>();
        if (request.getImageIds() != null) {
            for (var imageId : request.getImageIds()) {
                images.add(uploadedFileService.getImageForOwner(imageId, owner.getId()));
            }
        }
        var itemToCreate = new ItemDto(
                null, collection, owner, request.getName(), request.getDescription(),
                request.getVisibility(), request.getStatus(), null, null,
                tagService.getActiveTags(request.getTagIds()), images, 0L, false
        );
        var entityToSave = new ItemEntity(
                itemToCreate.getId(),
                itemToCreate.getCollectionId(),
                itemToCreate.getUser(),
                itemToCreate.getName(),
                itemToCreate.getDescription(),
                itemToCreate.getVisibility() == null ? VisibilityStatus.PUBLIC : itemToCreate.getVisibility(),
                itemToCreate.getStatus() == null ? ItemStatus.PENDING : itemToCreate.getStatus(),
                OffsetDateTime.now(),
                null,
                itemToCreate.getTags(),
                itemToCreate.getImages(),
                itemToCreate.getLikeCount(),
                itemToCreate.getIsDeleted()
        );
        return toResponseDto(toDto(repository.save(entityToSave)));
    }

    public CatalogResponseDto updateItem(Long id, String username, ItemRequestDto request) {
        repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found"));
        var owner = userService.getActiveUser(username);
        var item = findById(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found"));
        if (!item.getUser().getId().equals(owner.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can edit this item");
        }
        var collectionId = request.getCollectionId() == null ? item.getCollectionId().getId() : request.getCollectionId();
        var collection = collectionService.findById(collectionId)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection not found"));
        if (!collection.getOwner().getId().equals(owner.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Collection belongs to another user");
        }
        var images = item.getImages();
        if (request.getImageIds() != null) {
            images = new ArrayList<>();
            for (var imageId : request.getImageIds()) {
                images.add(uploadedFileService.getImageForOwner(imageId, owner.getId()));
            }
        }
        var itemToUpdate = new ItemDto(
                item.getId(), collection, owner,
                request.getName() == null ? item.getName() : request.getName(),
                request.getDescription() == null ? item.getDescription() : request.getDescription(),
                request.getVisibility() == null ? item.getVisibility() : request.getVisibility(),
                request.getStatus() == null ? item.getStatus() : request.getStatus(),
                item.getCreatedAt(), item.getUpdatedAt(),
                request.getTagIds() == null ? item.getTags() : tagService.getActiveTags(request.getTagIds()),
                images, item.getLikeCount(), item.getIsDeleted()
        );
        var entityToSave = new ItemEntity(
                itemToUpdate.getId(),
                itemToUpdate.getCollectionId(),
                itemToUpdate.getUser(),
                itemToUpdate.getName(),
                itemToUpdate.getDescription(),
                itemToUpdate.getVisibility() == null ? VisibilityStatus.PUBLIC : itemToUpdate.getVisibility(),
                itemToUpdate.getStatus() == null ? ItemStatus.PENDING : itemToUpdate.getStatus(),
                itemToUpdate.getCreatedAt(),
                OffsetDateTime.now(),
                itemToUpdate.getTags(),
                itemToUpdate.getImages(),
                itemToUpdate.getLikeCount(),
                itemToUpdate.getIsDeleted()
        );
        return toResponseDto(toDto(repository.save(entityToSave)));
    }

    public void deleteItem(Long id, String username) {
        var owner = userService.getActiveUser(username);
        var item = findById(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found"));
        if (!item.getUser().getId().equals(owner.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the owner can delete this item");
        }
        deleteItemById(id);
    }

    private CatalogResponseDto toResponseDto(ItemDto item) {
        return new CatalogResponseDto(
                item.getId(), item.getUser().getId(), item.getCollectionId().getId(),
                item.getName(), item.getDescription(), item.getVisibility().name(), item.getStatus().name(),
                null, null,
                item.getTags().stream().filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                        .map(value -> new TagDto(value.getId(), value.getName(), false)).toList(),
                item.getImages().stream().filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                        .map(value -> new CatalogResponseDto.ImageDto(value.getId(), value.getUri())).toList(),
                item.getLikeCount()
        );
    }
    @Transactional
    public LikeCountDto addLike(Long id, String username) {
        var viewer = userService.getActiveUser(username);
        var entity = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found"));
        var collection = collectionService.getActiveCollection(entity.getCollectionId().getId());
        if (Boolean.TRUE.equals(entity.getIsDeleted()) || Boolean.TRUE.equals(entity.getUser().getIsDeleted()) ||
                !collectionService.canRead(collection, viewer) ||
                !(entity.getUser().getId().equals(viewer.getId()) ||
                        entity.getVisibility() == VisibilityStatus.PUBLIC)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found");
        }
        var count = entity.getLikeCount() == null ? 0L : entity.getLikeCount();
        entity.setLikeCount(Math.addExact(count, 1L));
        if (!entity.getUser().getId().equals(viewer.getId())) {
            reputationService.change(entity.getUser().getId(), 10);
        }
        repository.save(entity);
        return new LikeCountDto(entity.getId(), entity.getLikeCount());
    }

    @Transactional
    public LikeCountDto removeLike(Long id, String username) {
        var viewer = userService.getActiveUser(username);
        var entity = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found"));
        var collection = collectionService.getActiveCollection(entity.getCollectionId().getId());
        if (Boolean.TRUE.equals(entity.getIsDeleted()) || Boolean.TRUE.equals(entity.getUser().getIsDeleted()) ||
                !collectionService.canRead(collection, viewer) ||
                !(entity.getUser().getId().equals(viewer.getId()) ||
                        entity.getVisibility() == VisibilityStatus.PUBLIC)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found");
        }
        var count = entity.getLikeCount() == null ? 0L : entity.getLikeCount();
        entity.setLikeCount(Math.max(0L, count - 1L));
        if (count > 0 && !entity.getUser().getId().equals(viewer.getId())) {
            reputationService.change(entity.getUser().getId(), -10);
        }
        repository.save(entity);
        return new LikeCountDto(entity.getId(), entity.getLikeCount());
    }

}
