package ru.MyCollection.App.service;

import ru.MyCollection.App.repository.CommentVoteRepository;

import java.util.Objects;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.*;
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
    private final ReputationService reputationService;
    private final CommentVoteRepository voteRepository;
    private final ProfileService profileService;
    private final UserService userService;
    private final UploadedFileService uploadedFileService;
    private final PostService postService;

    @Transactional(readOnly = true)
    public Optional<CommentEntity> findById(Long id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }

    @Transactional(readOnly = true)
    public PageDto<CommentDto> findAll(String username, Long postId, Long parentId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Invalid pagination");
        }
        var user = username == null ? null : userService.getActiveUser(username);
        if (postId != null) {
            postService.getReadable(postId, username);
        }
        if (parentId != null) {
            var parent = getReadable(parentId, username);
            if (postId != null && !parent.getPost().getId().equals(postId)) {
                throw new IllegalArgumentException("Parent must belong to the requested post");
            }
        }
        var result = repository.findFeed(postId, parentId,
                PageRequest.of(page, size));
        return new PageDto<>(result.getContent().stream().map(value -> toDto(value, username)).toList(),
                page, size, result.hasNext());
    }

    @Transactional(readOnly = true)
    public CommentDto getById(Long id, String username) {
        return toDto(getReadable(id, username), username);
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
                OffsetDateTime.now(), 0L, 0L, false,
                uploadedFileService.getMediaForOwner(request.getMedia(), user.getId())
        );
        return toDto(repository.save(entityToSave), username);
    }

    public CommentDto updateById(Long id, CommentDto request, String username) {
        var user = userService.getActiveUser(username);
        var entity = getLockedEntity(id);
        if (!isStaff(user) && !entity.getAuthor().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (request.getPost() == null || request.getPost().getId() == null) {
            throw new IllegalArgumentException("Post ID is required");
        }
        var post = postService.getReadable(request.getPost().getId(), username);
        if (!entity.getPost().getId().equals(post.getId()) ||
                !Objects.equals(entity.getParent() == null ? null : entity.getParent().getId(),
                        request.getParent() == null ? null : request.getParent().getId())) {
            throw new IllegalArgumentException("Post and parent cannot be changed");
        }
        var parent = entity.getParent();
        var entityToSave = new CommentEntity(
                entity.getId(), post, entity.getAuthor(), parent, request.getBody(),
                entity.getCreatedAt(), entity.getUpvoteCount(), entity.getDownvoteCount(), entity.getIsDeleted(),
                request.getMedia() == null ? entity.getMedia() :
                uploadedFileService.getMediaForOwner(request.getMedia(), entity.getAuthor().getId())
        );
        return toDto(repository.save(entityToSave), username);
    }

    public CommentDto deleteById(Long id, String username) {
        var user = userService.getActiveUser(username);
        var entity = getLockedEntity(id);
        if (!isStaff(user) && !entity.getAuthor().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        entity.setIsDeleted(true);
        return toDto(repository.save(entity), username);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public CommentDto finalDeleteById(Long id) {
        var entity = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var result = toDto(entity, null);
        try {
            voteRepository.deleteByTargetId(id);
            voteRepository.flush();
            repository.delete(entity);
            repository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Record is still referenced", exception);
        }
        return result;
    }

    public VoteDto vote(Long id, VoteRequestDto request, String username) {
        var user = userService.getActiveUser(username);
        if (request.getValue() == null || request.getValue() < -1 || request.getValue() > 1) {
            throw new IllegalArgumentException("Vote must be -1, 0 or 1");
        }
        var entity = getLockedEntity(id);
        getReadable(id, username);
        var vote = voteRepository.findByTargetIdAndUserId(id, user.getId())
                .orElse(new CommentVoteEntity(entity, user, 0));
        var reputationDelta = request.getValue() - (Boolean.TRUE.equals(vote.getIsDeleted()) ? 0 : vote.getValue());
        vote.setIsDeleted(false);
        vote.setValue(request.getValue());
        voteRepository.saveAndFlush(vote);
        if (!entity.getAuthor().getId().equals(user.getId())) {
            reputationService.change(entity.getAuthor().getId(), reputationDelta);
        }
        entity.setUpvoteCount(voteRepository.countByTargetIdAndValueAndIsDeletedFalse(id, 1));
        entity.setDownvoteCount(voteRepository.countByTargetIdAndValueAndIsDeletedFalse(id, -1));
        repository.save(entity);
        return new VoteDto(entity.getUpvoteCount(), entity.getDownvoteCount(),
                entity.getUpvoteCount() - entity.getDownvoteCount(), request.getValue());
    }

    private CommentEntity getLockedEntity(Long id) {
        return repository.findLockedById(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private CommentEntity getEntity(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID is required");
        }
        return repository.findByIdAndIsDeletedFalse(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"));
    }

    private boolean isStaff(UserEntity user) {
        return user != null && user.getRoles() != null && user.getRoles().stream()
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

    private CommentDto toDto(CommentEntity entity, String username) {
        return new CommentDto(
                entity.getId(),
                new EntityReferenceDto(entity.getPost().getId()),
                profileService.getAuthor(entity.getAuthor()),
                entity.getParent() == null ? null : new EntityReferenceDto(entity.getParent().getId()),
                entity.getBody(),
                entity.getCreatedAt(),
                entity.getUpvoteCount(),
                entity.getDownvoteCount(),
                entity.getIsDeleted(),
                entity.getMedia() == null ? List.of() : new ArrayList<>(entity.getMedia()),
                username == null ? 0 : voteRepository.findByTargetIdAndUserIdAndIsDeletedFalse(entity.getId(),
                        userService.getActiveUser(username).getId()).map(value -> value.getValue()).orElse(0),
                entity.getUpvoteCount() - entity.getDownvoteCount(),
                repository.countByParentIdAndIsDeletedFalseAndAuthorIsDeletedFalse(entity.getId()),
                entity.getParent() == null ? null : entity.getParent().getId()
        );
    }
}

