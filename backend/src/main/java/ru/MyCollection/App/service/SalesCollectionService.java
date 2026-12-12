package ru.MyCollection.App.service;

import ru.MyCollection.App.dto.TagDto;

import org.springframework.dao.DataIntegrityViolationException;

import lombok.AllArgsConstructor;
import ru.MyCollection.App.repository.RequestCollectionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.SalesCollectionDto;
import ru.MyCollection.App.dto.SalesDto;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.repository.SalesCollectionRepository;
import java.time.OffsetDateTime;
import ru.MyCollection.App.model.entityEnums.SalesStatus;
import ru.MyCollection.App.dto.CatalogResponseDto;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
@AllArgsConstructor
public class SalesCollectionService {
    private final SalesCollectionRepository repository;
    private final RequestCollectionRepository requestRepository;
    private final CollectionService collectionService;
    private final UserService userService;

    @Transactional(readOnly = true)
    public List<SalesDto> findApprovedAdvertisements() {
        return repository.findApprovedAdvertisements().stream().map(sale -> {
            var object = sale.getCollection();
            var images = new ArrayList<CatalogResponseDto.ImageDto>();
            var cover = object.getCoverFile();
            if (cover != null && !Boolean.TRUE.equals(cover.getIsDeleted())) {
                images.add(new CatalogResponseDto.ImageDto(cover.getId(), cover.getUri()));
            }
            return new SalesDto(
                    sale.getId(),
                    "COLLECTION",
                    object.getId(),
                    object.getOwner().getId(),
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
                                    false))
                            .toList(),
                    sale.getLocation()
            );
        }).toList();
    }



    @Transactional(readOnly = true)
    public Optional<SalesCollectionEntity> findById(Long id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }

    @Transactional(readOnly = true)
    public List<SalesCollectionDto> findAll(String username) {
        var user = userService.getActiveUser(username);
        return repository.findAllByIsDeletedFalse().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .filter(value -> isStaff(user) || value.getCollection().getOwner().getId().equals(user.getId()))
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public SalesCollectionDto getById(Long id, String username) {
        var entity = getEntity(id);
        var user = userService.getActiveUser(username);
        if (!isStaff(user) && !entity.getCollection().getOwner().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return toDto(entity);
    }

    public SalesCollectionDto create(SalesCollectionDto request, String username) {
        var user = userService.getActiveUser(username);
        if (request.getCollection() == null || request.getCollection().getId() == null) {
            throw new IllegalArgumentException("Collection ID is required");
        }
        var linked = collectionService.findById(request.getCollection().getId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Collection not found"));
        if (!isStaff(user) && !linked.getOwner().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (repository.existsByCollectionId(linked.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Record already exists, including soft-deleted records");
        }
        var entityToSave = new SalesCollectionEntity(
                null, linked,
                request.getPrice(), OffsetDateTime.now(), null,
                SalesStatus.PENDING,
                false, request.getLocation()
        );
        return toDto(repository.save(entityToSave));
    }

    public SalesCollectionDto updateById(Long id, SalesCollectionDto request, String username) {
        var entity = getEntity(id);
        var user = userService.getActiveUser(username);
        if (!isStaff(user) && !entity.getCollection().getOwner().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (request.getCollection() == null || !entity.getCollection().getId().equals(request.getCollection().getId())) {
            throw new IllegalArgumentException("Related collection cannot be changed");
        }
        var entityToSave = new SalesCollectionEntity(
                entity.getId(), entity.getCollection(),
                request.getPrice(), entity.getCreatedAt(), OffsetDateTime.now(),
                entity.getStatus(),
                entity.getIsDeleted(), request.getLocation() == null ? entity.getLocation() : request.getLocation()
        );
        return toDto(repository.save(entityToSave));
    }

    public SalesCollectionDto deleteById(Long id, String username) {
        var entity = getEntity(id);
        var user = userService.getActiveUser(username);
        if (!isStaff(user) && !entity.getCollection().getOwner().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        entity.setIsDeleted(true);
        entity.setStatus(SalesStatus.PENDING);
        requestRepository.findAllBySalesCollectionIdAndIsDeletedFalse(id)
                .forEach(request -> request.setIsDeleted(true));
        entity.setUpdatedAt(OffsetDateTime.now());
        return toDto(repository.save(entity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public SalesCollectionDto finalDeleteById(Long id) {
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

    private SalesCollectionEntity getEntity(Long id) {
        return repository.findByIdAndIsDeletedFalse(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "SalesCollection not found"));
    }

    private boolean isStaff(UserEntity user) {
        return user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> !Boolean.TRUE.equals(role.getIsDeleted()) &&
                        ("ROLE_ADMIN".equals(role.getName()) || "ROLE_MODERATOR".equals(role.getName())));
    }

    private SalesCollectionDto toDto(SalesCollectionEntity entity) {
        return new SalesCollectionDto(
                entity.getId(), entity.getCollection(),
                entity.getPrice(), entity.getCreatedAt(), entity.getUpdatedAt(),
                entity.getStatus(),
                entity.getIsDeleted(), entity.getLocation()
        );
    }
}

