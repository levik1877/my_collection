package ru.MyCollection.App.service;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.RequestItemDto;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.RequestStatus;
import ru.MyCollection.App.repository.RequestItemRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
@AllArgsConstructor
public class RequestItemService {
    private final RequestItemRepository repository;
    private final SalesItemService salesItemService;
    private final UserService userService;

    @Transactional(readOnly = true)
    public Optional<RequestItemEntity> findById(Long id) {
        return repository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<RequestItemDto> findAll(String username) {
        var user = userService.getActiveUser(username);
        return repository.findAll().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .filter(value -> isStaff(user) || value.getSalesItem().getItem().getUser().getId().equals(user.getId()))
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public RequestItemDto getById(Long id, String username) {
        var entity = getEntity(id);
        var user = userService.getActiveUser(username);
        if (!isStaff(user) && !entity.getSalesItem().getItem().getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return toDto(entity);
    }

    public RequestItemDto create(RequestItemDto request, String username) {
        var user = userService.getActiveUser(username);
        if (request.getSalesItem() == null || request.getSalesItem().getId() == null) {
            throw new IllegalArgumentException("SalesItem ID is required");
        }
        var linked = salesItemService.findById(request.getSalesItem().getId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "SalesItem not found"));
        if (!isStaff(user) && !linked.getItem().getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (repository.existsBySalesItemId(linked.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Record already exists, including soft-deleted records");
        }
        var entityToSave = new RequestItemEntity(
                null, linked,
                RequestStatus.PENDING, null,
                false
        );
        return toDto(repository.save(entityToSave));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public RequestItemDto updateById(Long id, RequestItemDto request, String username) {
        var entity = getEntity(id);
        var user = userService.getActiveUser(username);
        if (!isStaff(user) && !entity.getSalesItem().getItem().getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (request.getSalesItem() == null || !entity.getSalesItem().getId().equals(request.getSalesItem().getId())) {
            throw new IllegalArgumentException("Related salesItem cannot be changed");
        }
        var status = request.getStatus() == null ? entity.getStatus() : request.getStatus();
        var entityToSave = new RequestItemEntity(
                entity.getId(), entity.getSalesItem(),
                status, status == RequestStatus.PENDING ? null : user,
                entity.getIsDeleted()
        );
        return toDto(repository.save(entityToSave));
    }

    public RequestItemDto deleteById(Long id, String username) {
        var entity = getEntity(id);
        var user = userService.getActiveUser(username);
        if (!isStaff(user) && !entity.getSalesItem().getItem().getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        entity.setIsDeleted(true);
        return toDto(repository.save(entity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public RequestItemDto finalDeleteById(Long id) {
        var entity = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var result = toDto(entity);
        try {
            repository.delete(entity);
            repository.flush();
        } catch (org.springframework.dao.DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Record is still referenced", exception);
        }
        return result;
    }

    private RequestItemEntity getEntity(Long id) {
        return repository.findById(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "RequestItem not found"));
    }

    private boolean isStaff(UserEntity user) {
        return user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> !Boolean.TRUE.equals(role.getIsDeleted()) &&
                        ("ROLE_ADMIN".equals(role.getName()) || "ROLE_MODERATOR".equals(role.getName())));
    }

    private RequestItemDto toDto(RequestItemEntity entity) {
        return new RequestItemDto(
                entity.getId(), entity.getSalesItem(),
                entity.getStatus(), entity.getCheckerModerator(),
                entity.getIsDeleted()
        );
    }
}

