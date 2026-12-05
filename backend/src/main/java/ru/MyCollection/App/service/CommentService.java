package ru.MyCollection.App.service;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.CommentDto;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.*;
import ru.MyCollection.App.repository.CommentRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.ArrayList;

@Service
@Transactional
@AllArgsConstructor
public class CommentService {
    private final CommentRepository repository;
    private final UserService userService;
    private final PostService postService;

    @Transactional(readOnly = true)
    public Optional<CommentEntity> findById(Long id) {
        return repository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<CommentDto> findAll(String username) {
        var user = userService.getActiveUser(username);
        return repository.findAll().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .filter(value -> !Boolean.TRUE.equals(value.getAuthor().getIsDeleted()) &&
                        !Boolean.TRUE.equals(value.getPost().getIsDeleted()) &&
                        !Boolean.TRUE.equals(value.getPost().getCommunity().getIsDeleted()) &&
                        !Boolean.TRUE.equals(value.getPost().getAuthor().getIsDeleted()) &&
                        (isStaff(user) || value.getPost().getAuthor().getId().equals(user.getId()) ||
                                value.getPost().getStatus() == PostStatus.APPROVED))
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public CommentDto getById(Long id, String username) {
        userService.getActiveUser(username);
        return toDto(getReadable(id, username));
    }

    public CommentDto create(CommentDto request, String username) {
        var user = userService.getActiveUser(username);
        if (request.getPost() == null || request.getPost().getId() == null) {
            throw new IllegalArgumentException("Post ID is required");
        }
        var post = postService.getReadable(request.getPost().getId(), username);
        var parent = request.getParent() == null ? null : getEntity(request.getParent().getId());
        if (parent != null && !parent.getPost().getId().equals(post.getId())) {
            throw new IllegalArgumentException("Parent must belong to the same post");
        }
        var entityToSave = new CommentEntity(
                null, post, user, parent, request.getBody(),
                OffsetDateTime.now(), 0L, 0L, false
        );
        return toDto(repository.save(entityToSave));
    }

    public CommentDto updateById(Long id, CommentDto request, String username) {
        var user = userService.getActiveUser(username);
        var entity = getEntity(id);
        if (!isStaff(user) && !entity.getAuthor().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (request.getPost() == null || request.getPost().getId() == null) {
            throw new IllegalArgumentException("Post ID is required");
        }
        var post = postService.getReadable(request.getPost().getId(), username);
        if (!entity.getPost().getId().equals(post.getId()) ||
                !java.util.Objects.equals(entity.getParent() == null ? null : entity.getParent().getId(),
                        request.getParent() == null ? null : request.getParent().getId())) {
            throw new IllegalArgumentException("Post and parent cannot be changed");
        }
        var parent = entity.getParent();
        var entityToSave = new CommentEntity(
                entity.getId(), post, entity.getAuthor(), parent, request.getBody(),
                entity.getCreatedAt(), entity.getUpvoteCount(), entity.getDownvoteCount(), entity.getIsDeleted()
        );
        return toDto(repository.save(entityToSave));
    }

    public CommentDto deleteById(Long id, String username) {
        var user = userService.getActiveUser(username);
        var entity = getEntity(id);
        if (!isStaff(user) && !entity.getAuthor().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        entity.setIsDeleted(true);
        return toDto(repository.save(entity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public CommentDto finalDeleteById(Long id) {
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

    private CommentEntity getEntity(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID is required");
        }
        return repository.findById(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));
    }

    private boolean isStaff(UserEntity user) {
        return user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> !Boolean.TRUE.equals(role.getIsDeleted()) &&
                        ("ROLE_ADMIN".equals(role.getName()) || "ROLE_MODERATOR".equals(role.getName())));
    }

    @Transactional(readOnly = true)
    public CommentEntity getReadable(Long id, String username) {
        var entity = getEntity(id);
        postService.getReadable(entity.getPost().getId(), username);
        if (Boolean.TRUE.equals(entity.getAuthor().getIsDeleted())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found");
        }
        return entity;
    }

    private CommentDto toDto(CommentEntity entity) {
        return new CommentDto(
                entity.getId(),
                entity.getPost(),
                entity.getAuthor(),
                entity.getParent(),
                entity.getBody(),
                entity.getCreatedAt(),
                entity.getUpvoteCount(),
                entity.getDownvoteCount(),
                entity.getIsDeleted()
        );
    }
}

