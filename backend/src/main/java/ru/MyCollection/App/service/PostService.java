package ru.MyCollection.App.service;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.PostDto;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.*;
import ru.MyCollection.App.repository.PostRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.ArrayList;

@Service
@Transactional
@AllArgsConstructor
public class PostService {
    private final PostRepository repository;
    private final UserService userService;
    private final CommunityService communityService;
    private final TagService tagService;

    @Transactional(readOnly = true)
    public Optional<PostEntity> findById(Long id) {
        return repository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<PostDto> findAll(String username) {
        var user = userService.getActiveUser(username);
        return repository.findAll().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .filter(value -> !Boolean.TRUE.equals(value.getCommunity().getIsDeleted()) &&
                        !Boolean.TRUE.equals(value.getAuthor().getIsDeleted()) &&
                        (isStaff(user) || value.getAuthor().getId().equals(user.getId()) ||
                                value.getStatus() == PostStatus.APPROVED))
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public PostDto getById(Long id, String username) {
        userService.getActiveUser(username);
        return toDto(getReadable(id, username));
    }

    public PostDto create(PostDto request, String username) {
        var user = userService.getActiveUser(username);
        if (request.getCommunity() == null || request.getCommunity().getId() == null) {
            throw new IllegalArgumentException("Community ID is required");
        }
        var community = communityService.findById(request.getCommunity().getId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Community not found"));
        var tagIds = new java.util.HashSet<Long>();
        if (request.getTags() != null) {
            for (var tag : request.getTags()) {
                if (tag == null || tag.getId() == null) {
                    throw new IllegalArgumentException("Tag ID is required");
                }
                tagIds.add(tag.getId());
            }
        }
        var tags = tagService.getActiveTags(tagIds);
        var status = isStaff(user) && request.getStatus() != null ? request.getStatus() : PostStatus.PENDING;
        var entityToSave = new PostEntity(
                null, user, community, request.getTitle(), request.getBody(),
                OffsetDateTime.now(), 0L, 0L,
                status, tags, false
        );
        return toDto(repository.save(entityToSave));
    }

    public PostDto updateById(Long id, PostDto request, String username) {
        var user = userService.getActiveUser(username);
        var entity = getEntity(id);
        if (!isStaff(user) && !entity.getAuthor().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (request.getCommunity() == null || request.getCommunity().getId() == null) {
            throw new IllegalArgumentException("Community ID is required");
        }
        var community = communityService.findById(request.getCommunity().getId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Community not found"));
        var tagIds = new java.util.HashSet<Long>();
        if (request.getTags() != null) {
            for (var tag : request.getTags()) {
                if (tag == null || tag.getId() == null) {
                    throw new IllegalArgumentException("Tag ID is required");
                }
                tagIds.add(tag.getId());
            }
        }
        var tags = request.getTags() == null ? entity.getTags() : tagService.getActiveTags(tagIds);
        var status = isStaff(user) && request.getStatus() != null ? request.getStatus() : PostStatus.PENDING;
        var entityToSave = new PostEntity(
                entity.getId(), entity.getAuthor(), community, request.getTitle(), request.getBody(),
                entity.getCreatedAt(), entity.getUpvoteCount(), entity.getDownvoteCount(),
                status, tags, entity.getIsDeleted()
        );
        return toDto(repository.save(entityToSave));
    }

    public PostDto deleteById(Long id, String username) {
        var user = userService.getActiveUser(username);
        var entity = getEntity(id);
        if (!isStaff(user) && !entity.getAuthor().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        entity.setIsDeleted(true);
        return toDto(repository.save(entity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public PostDto finalDeleteById(Long id) {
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

    private PostEntity getEntity(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID is required");
        }
        return repository.findById(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
    }

    private boolean isStaff(UserEntity user) {
        return user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> !Boolean.TRUE.equals(role.getIsDeleted()) &&
                        ("ROLE_ADMIN".equals(role.getName()) || "ROLE_MODERATOR".equals(role.getName())));
    }

    @Transactional(readOnly = true)
    public PostEntity getReadable(Long id, String username) {
        var user = userService.getActiveUser(username);
        var entity = getEntity(id);
        if (Boolean.TRUE.equals(entity.getCommunity().getIsDeleted()) ||
                Boolean.TRUE.equals(entity.getAuthor().getIsDeleted()) ||
                !(isStaff(user) || entity.getAuthor().getId().equals(user.getId()) ||
                        entity.getStatus() == PostStatus.APPROVED)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found");
        }
        return entity;
    }

    private PostDto toDto(PostEntity entity) {
        return new PostDto(
                entity.getId(),
                entity.getAuthor(),
                entity.getCommunity(),
                entity.getTitle(),
                entity.getBody(),
                entity.getCreatedAt(),
                entity.getUpvoteCount(),
                entity.getDownvoteCount(),
                entity.getStatus(),
                entity.getTags() == null ? List.of() : new ArrayList<>(entity.getTags()),
                entity.getIsDeleted()
        );
    }
}

