package ru.MyCollection.App.service;

import ru.MyCollection.App.dto.TagDto;

import org.springframework.dao.DataIntegrityViolationException;

import lombok.AllArgsConstructor;
import ru.MyCollection.App.repository.RequestItemRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.SalesDto;
import ru.MyCollection.App.dto.SalesItemDto;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.repository.SalesItemRepository;
import java.time.OffsetDateTime;
import ru.MyCollection.App.model.entityEnums.SalesStatus;
import ru.MyCollection.App.dto.CatalogResponseDto;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
@AllArgsConstructor
public class SalesItemService {
    private final SalesItemRepository repository;
    private final RequestItemRepository requestRepository;
    private final ItemService itemService;
    private final UserService userService;

    @Transactional(readOnly = true)
    public List<SalesDto> findApprovedAdvertisements() {
        return repository.findApprovedAdvertisements().stream().map(sale -> {
            var object = sale.getItem();
            var images = new ArrayList<CatalogResponseDto.ImageDto>();
            if (object.getImages() != null) {
                object.getImages().stream()
                        .filter(file -> !Boolean.TRUE.equals(file.getIsDeleted()))
                        .sorted(Comparator.comparing(UploadedFileEntity::getId))
                        .forEach(file -> images.add(new CatalogResponseDto.ImageDto(file.getId(), file.getUri())));
            }
            return new SalesDto(
                    sale.getId(),
                    "ITEM",
                    object.getId(),
                    object.getUser().getId(),
                    object.getName(),
                    object.getDescription(),
                    sale.getPrice(),
                    sale.getCreatedAt(),
                    sale.getUpdatedAt(),
                    images,
                    object.getTags().stream().filter(t -> !Boolean.TRUE.equals(t.getIsDeleted()))
                            .map(t -> new TagDto(
                                    t.getId(),
                                    t.getName(),
                                    false
                            )).toList(),
                    sale.getLocation()
            );
        }).toList();
    }



    @Transactional(readOnly = true)
    public Optional<SalesItemEntity> findById(Long id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }

    @Transactional(readOnly = true)
    public List<SalesItemDto> findAll(String username) {
        var user = userService.getActiveUser(username);
        return repository.findAllByIsDeletedFalse().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .filter(value -> isStaff(user) || value.getItem().getUser().getId().equals(user.getId()))
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public SalesItemDto getById(Long id, String username) {
        var entity = getEntity(id);
        var user = userService.getActiveUser(username);
        if (!isStaff(user) && !entity.getItem().getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return toDto(entity);
    }

    public SalesItemDto create(SalesItemDto request, String username) {
        var user = userService.getActiveUser(username);
        if (request.getItem() == null || request.getItem().getId() == null) {
            throw new IllegalArgumentException("Item ID is required");
        }
        var linked = itemService.findById(request.getItem().getId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found"));
        if (!isStaff(user) && !linked.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (repository.existsByItemId(linked.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Record already exists, including soft-deleted records");
        }
        var entityToSave = new SalesItemEntity(
                null, linked,
                request.getPrice(), OffsetDateTime.now(), null,
                SalesStatus.PENDING,
                false, request.getLocation()
        );
        return toDto(repository.save(entityToSave));
    }

    public SalesItemDto updateById(Long id, SalesItemDto request, String username) {
        var entity = getEntity(id);
        var user = userService.getActiveUser(username);
        if (!isStaff(user) && !entity.getItem().getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (request.getItem() == null || !entity.getItem().getId().equals(request.getItem().getId())) {
            throw new IllegalArgumentException("Related item cannot be changed");
        }
        var entityToSave = new SalesItemEntity(
                entity.getId(), entity.getItem(),
                request.getPrice(), entity.getCreatedAt(), OffsetDateTime.now(),
                entity.getStatus(),
                entity.getIsDeleted(), request.getLocation() == null ? entity.getLocation() : request.getLocation()
        );
        return toDto(repository.save(entityToSave));
    }

    public SalesItemDto deleteById(Long id, String username) {
        var entity = getEntity(id);
        var user = userService.getActiveUser(username);
        if (!isStaff(user) && !entity.getItem().getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        entity.setIsDeleted(true);
        entity.setStatus(SalesStatus.PENDING);
        requestRepository.findAllBySalesItemIdAndIsDeletedFalse(id)
                .forEach(request -> request.setIsDeleted(true));
        entity.setUpdatedAt(OffsetDateTime.now());
        return toDto(repository.save(entity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public SalesItemDto finalDeleteById(Long id) {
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

    private SalesItemEntity getEntity(Long id) {
        return repository.findByIdAndIsDeletedFalse(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "SalesItem not found"));
    }

    private boolean isStaff(UserEntity user) {
        return user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> !Boolean.TRUE.equals(role.getIsDeleted()) &&
                        ("ROLE_ADMIN".equals(role.getName()) || "ROLE_MODERATOR".equals(role.getName())));
    }

    private SalesItemDto toDto(SalesItemEntity entity) {
        return new SalesItemDto(
                entity.getId(), entity.getItem(),
                entity.getPrice(), entity.getCreatedAt(), entity.getUpdatedAt(),
                entity.getStatus(),
                entity.getIsDeleted(), entity.getLocation()
        );
    }
}

