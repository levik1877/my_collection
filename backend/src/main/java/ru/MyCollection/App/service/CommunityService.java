package ru.MyCollection.App.service;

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

    @Transactional(readOnly = true)
    public Optional<CommunityEntity> findById(Long id) {
        return repository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<CommunityDto> findAll(String username) {
        var user = userService.getActiveUser(username);
        return repository.findAll().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public CommunityDto getById(Long id, String username) {
        userService.getActiveUser(username);
        return toDto(getEntity(id));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public CommunityDto create(CommunityDto request, String username) {
        var user = userService.getActiveUser(username);
        var entityToSave = new CommunityEntity(
                null, request.getName(), request.getDescription(), false
        );
        return toDto(repository.save(entityToSave));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public CommunityDto updateById(Long id, CommunityDto request, String username) {
        var user = userService.getActiveUser(username);
        var entity = getEntity(id);
        var entityToSave = new CommunityEntity(
                entity.getId(), request.getName(), request.getDescription(), entity.getIsDeleted()
        );
        return toDto(repository.save(entityToSave));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public CommunityDto deleteById(Long id, String username) {
        var user = userService.getActiveUser(username);
        var entity = getEntity(id);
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
        } catch (org.springframework.dao.DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Record is still referenced", exception);
        }
        return result;
    }

    private CommunityEntity getEntity(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID is required");
        }
        return repository.findById(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Community not found"));
    }

    private boolean isStaff(UserEntity user) {
        return user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> !Boolean.TRUE.equals(role.getIsDeleted()) &&
                        ("ROLE_ADMIN".equals(role.getName()) || "ROLE_MODERATOR".equals(role.getName())));
    }

    private CommunityDto toDto(CommunityEntity entity) {
        return new CommunityDto(
                entity.getId(),
                entity.getName(),
                entity.getDescription(),
                entity.getIsDeleted()
        );
    }
}

