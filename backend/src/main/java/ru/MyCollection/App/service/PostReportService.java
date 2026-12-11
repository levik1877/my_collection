package ru.MyCollection.App.service;

import org.springframework.dao.DataIntegrityViolationException;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.PostReportDto;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.*;
import ru.MyCollection.App.repository.PostReportRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.ArrayList;

@Service
@Transactional
@AllArgsConstructor
public class PostReportService {
    private final PostReportRepository repository;
    private final UserService userService;
    private final PostService postService;

    @Transactional(readOnly = true)
    public Optional<PostReportEntity> findById(Long id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    @Transactional(readOnly = true)
    public List<PostReportDto> findAll(String username) {
        var user = userService.getActiveUser(username);
        return repository.findAllByIsDeletedFalse().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .map(this::toDto).toList();
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    @Transactional(readOnly = true)
    public PostReportDto getById(Long id, String username) {
        userService.getActiveUser(username);
        return toDto(getEntity(id));
    }

    public PostReportDto create(PostReportDto request, String username) {
        var user = userService.getActiveUser(username);
        if (request.getPost() == null || request.getPost().getId() == null) {
            throw new IllegalArgumentException("Post ID is required");
        }
        var linked = postService.getReadable(request.getPost().getId(), username);
        if (linked.getAuthor().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot report your own post");
        }
        var entityToSave = new PostReportEntity(
                null, linked, request.getMessage(),
                ReportStatus.PENDING, null, false, user, OffsetDateTime.now(), null
        );
        return toDto(repository.save(entityToSave));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public PostReportDto updateById(Long id, PostReportDto request, String username) {
        var user = userService.getActiveUser(username);
        var entity = getEntity(id);
        if (request.getPost() == null || request.getPost().getId() == null) {
            throw new IllegalArgumentException("Post ID is required");
        }
        if (!entity.getPost().getId().equals(request.getPost().getId())) {
            throw new IllegalArgumentException("Reported object cannot be changed");
        }
        var linked = entity.getPost();
        var status = request.getStatus() == null ? entity.getStatus() : request.getStatus();
        var entityToSave = new PostReportEntity(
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
    public PostReportDto deleteById(Long id, String username) {
        var user = userService.getActiveUser(username);
        var entity = getEntity(id);
        entity.setIsDeleted(true);
        return toDto(repository.save(entity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public PostReportDto finalDeleteById(Long id) {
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

    private PostReportEntity getEntity(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID is required");
        }
        return repository.findByIdAndIsDeletedFalse(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "PostReport not found"));
    }

    private boolean isStaff(UserEntity user) {
        return user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> !Boolean.TRUE.equals(role.getIsDeleted()) &&
                        ("ROLE_ADMIN".equals(role.getName()) || "ROLE_MODERATOR".equals(role.getName())));
    }

    private PostReportDto toDto(PostReportEntity entity) {
        return new PostReportDto(
                entity.getId(),
                entity.getPost(),
                entity.getMessage(),
                entity.getStatus(),
                entity.getCheckerModerator(),
                entity.getIsDeleted(), entity.getAuthor(), entity.getCreatedAt(), entity.getCheckedAt()
        );
    }
}

