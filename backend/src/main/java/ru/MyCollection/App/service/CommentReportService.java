package ru.MyCollection.App.service;

import org.springframework.dao.DataIntegrityViolationException;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.CommentReportDto;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.*;
import ru.MyCollection.App.repository.CommentReportRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.ArrayList;

@Service
@Transactional
@AllArgsConstructor
public class CommentReportService {
    private final CommentReportRepository repository;
    private final UserService userService;
    private final CommentService commentService;

    @Transactional(readOnly = true)
    public Optional<CommentReportEntity> findById(Long id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    @Transactional(readOnly = true)
    public List<CommentReportDto> findAll(String username) {
        var user = userService.getActiveUser(username);
        return repository.findAllByIsDeletedFalse().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .map(this::toDto).toList();
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    @Transactional(readOnly = true)
    public CommentReportDto getById(Long id, String username) {
        userService.getActiveUser(username);
        return toDto(getEntity(id));
    }

    public CommentReportDto create(CommentReportDto request, String username) {
        var user = userService.getActiveUser(username);
        if (request.getComment() == null || request.getComment().getId() == null) {
            throw new IllegalArgumentException("Comment ID is required");
        }
        var linked = commentService.getReadable(request.getComment().getId(), username);
        var entityToSave = new CommentReportEntity(
                null, linked, request.getMessage(),
                ReportStatus.PENDING, null, false, user, OffsetDateTime.now(), null
        );
        return toDto(repository.save(entityToSave));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public CommentReportDto updateById(Long id, CommentReportDto request, String username) {
        var user = userService.getActiveUser(username);
        var entity = getEntity(id);
        if (request.getComment() == null || request.getComment().getId() == null) {
            throw new IllegalArgumentException("Comment ID is required");
        }
        if (!entity.getComment().getId().equals(request.getComment().getId())) {
            throw new IllegalArgumentException("Reported object cannot be changed");
        }
        var linked = entity.getComment();
        var status = request.getStatus() == null ? entity.getStatus() : request.getStatus();
        var entityToSave = new CommentReportEntity(
                entity.getId(), linked, request.getMessage(),
                status, status == ReportStatus.PENDING ? null :
                        (request.getStatus() == null ? entity.getCheckerModerator() : user), entity.getIsDeleted(),
                entity.getAuthor(), entity.getCreatedAt(),
                status == ReportStatus.PENDING ? null :
                        (request.getStatus() == null ? entity.getCheckedAt() : OffsetDateTime.now())
        );
        return toDto(repository.save(entityToSave));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public CommentReportDto deleteById(Long id, String username) {
        var user = userService.getActiveUser(username);
        var entity = getEntity(id);
        entity.setIsDeleted(true);
        return toDto(repository.save(entity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public CommentReportDto finalDeleteById(Long id) {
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

    private CommentReportEntity getEntity(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID is required");
        }
        return repository.findByIdAndIsDeletedFalse(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "CommentReport not found"));
    }

    private boolean isStaff(UserEntity user) {
        return user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> !Boolean.TRUE.equals(role.getIsDeleted()) &&
                        ("ROLE_ADMIN".equals(role.getName()) || "ROLE_MODERATOR".equals(role.getName())));
    }

    private CommentReportDto toDto(CommentReportEntity entity) {
        return new CommentReportDto(
                entity.getId(),
                entity.getComment(),
                entity.getMessage(),
                entity.getStatus(),
                entity.getCheckerModerator(),
                entity.getIsDeleted(), entity.getAuthor(), entity.getCreatedAt(), entity.getCheckedAt()
        );
    }
}

