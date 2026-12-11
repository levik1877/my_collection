package ru.MyCollection.App.service;

import org.springframework.dao.DataIntegrityViolationException;

import lombok.AllArgsConstructor;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.RequestCollectionDto;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.RequestStatus;
import ru.MyCollection.App.model.entityEnums.SalesStatus;
import ru.MyCollection.App.model.entityEnums.CollectionStatus;
import ru.MyCollection.App.model.entityEnums.ItemStatus;
import ru.MyCollection.App.model.entityEnums.VisibilityStatus;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import ru.MyCollection.App.repository.RequestCollectionRepository;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
@AllArgsConstructor
public class RequestCollectionService {
    private final RequestCollectionRepository repository;
    private final EntityManager entityManager;
    private final SalesCollectionService salesCollectionService;
    private final UserService userService;

    @Transactional(readOnly = true)
    public Optional<RequestCollectionEntity> findById(Long id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }

    @Transactional(readOnly = true)
    public List<RequestCollectionDto> findAll(String username) {
        var user = userService.getActiveUser(username);
        return repository.findAllByIsDeletedFalse().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .filter(value -> isStaff(user) || value.getSalesCollection().getCollection().getOwner().getId().equals(user.getId()))
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public RequestCollectionDto getById(Long id, String username) {
        var entity = getEntity(id);
        var user = userService.getActiveUser(username);
        if (!isStaff(user) && !entity.getSalesCollection().getCollection().getOwner().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return toDto(entity);
    }

    public RequestCollectionDto create(RequestCollectionDto request, String username) {
        var user = userService.getActiveUser(username);
        if (request.getSalesCollection() == null || request.getSalesCollection().getId() == null) {
            throw new IllegalArgumentException("SalesCollection ID is required");
        }
        var linked = salesCollectionService.findById(request.getSalesCollection().getId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "SalesCollection not found"));
        if (!isStaff(user) && !linked.getCollection().getOwner().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        entityManager.refresh(linked, LockModeType.PESSIMISTIC_WRITE);
        if (repository.existsBySalesCollectionIdAndStatusAndIsDeletedFalse(linked.getId(), RequestStatus.PENDING)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A pending request already exists");
        }
        linked.setStatus(SalesStatus.PENDING);
        linked.setUpdatedAt(OffsetDateTime.now());
        var entityToSave = new RequestCollectionEntity(
                null, linked,
                RequestStatus.PENDING, null,
                false, OffsetDateTime.now(), null, null
        );
        return toDto(repository.save(entityToSave));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public RequestCollectionDto updateById(Long id, RequestCollectionDto request, String username) {
        var entity = getEntity(id);
        var user = userService.getActiveUser(username);
        if (!isStaff(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (request.getSalesCollection() == null || !entity.getSalesCollection().getId().equals(request.getSalesCollection().getId())) {
            throw new IllegalArgumentException("Related salesCollection cannot be changed");
        }
        var status = request.getStatus() == null ? entity.getStatus() : request.getStatus();
        var sale = entity.getSalesCollection();
        if (status == RequestStatus.APPROVED &&
                (Boolean.TRUE.equals(sale.getIsDeleted()) ||
                        Boolean.TRUE.equals(sale.getCollection().getIsDeleted()) ||
                        Boolean.TRUE.equals(sale.getCollection().getOwner().getIsDeleted()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot approve a deleted sale, object or owner");
        }
        sale.setStatus(SalesStatus.valueOf(status.name()));
        sale.setUpdatedAt(OffsetDateTime.now());
        var entityToSave = new RequestCollectionEntity(
                entity.getId(), entity.getSalesCollection(),
                status, status == RequestStatus.PENDING ? null : user,
                entity.getIsDeleted(), entity.getCreateAt(),
                status == RequestStatus.PENDING ? null : OffsetDateTime.now(),
                status == RequestStatus.PENDING ? null : request.getCheckedMessage()
        );
        return toDto(repository.save(entityToSave));
    }

    public RequestCollectionDto deleteById(Long id, String username) {
        var entity = getEntity(id);
        var user = userService.getActiveUser(username);
        if (!isStaff(user) && !entity.getSalesCollection().getCollection().getOwner().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        entity.getSalesCollection().setStatus(SalesStatus.PENDING);
        entity.getSalesCollection().setUpdatedAt(OffsetDateTime.now());
        entity.setIsDeleted(true);
        return toDto(repository.save(entity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public RequestCollectionDto finalDeleteById(Long id) {
        var entity = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        entity.getSalesCollection().setStatus(SalesStatus.PENDING);
        entity.getSalesCollection().setUpdatedAt(OffsetDateTime.now());
        var result = toDto(entity);
        try {
            repository.delete(entity);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Record is still referenced", exception);
        }
        return result;
    }

    private RequestCollectionEntity getEntity(Long id) {
        return repository.findByIdAndIsDeletedFalse(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "RequestCollection not found"));
    }

    private boolean isStaff(UserEntity user) {
        return user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> !Boolean.TRUE.equals(role.getIsDeleted()) &&
                        ("ROLE_ADMIN".equals(role.getName()) || "ROLE_MODERATOR".equals(role.getName())));
    }

    private RequestCollectionDto toDto(RequestCollectionEntity entity) {
        return new RequestCollectionDto(
                entity.getId(), entity.getSalesCollection(),
                entity.getStatus(), entity.getCheckerModerator(),
                entity.getIsDeleted(), entity.getCreateAt(), entity.getCheckedAt(), entity.getCheckedMessage()
        );
    }
}

