package ru.MyCollection.App.service;

import ru.MyCollection.App.repository.CommentRepository;
import ru.MyCollection.App.repository.PostVoteRepository;

import java.util.HashSet;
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
    private final ReputationService reputationService;
    private final PostVoteRepository voteRepository;
    private final ProfileService profileService;
    private final CommentRepository commentRepository;
    private final UserService userService;
    private final UploadedFileService uploadedFileService;
    private final CommunityService communityService;
    private final TagService tagService;

    @Transactional(readOnly = true)
    public Optional<PostEntity> findById(Long id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }

    @Transactional(readOnly = true)
    public PageDto<PostDto> findAll(String username, Long communityId, Long tagId, int page, int size, String sort) {
        if (page < 0 || size < 1 || size > 100 || !List.of("new", "top").contains(sort)) {
            throw new IllegalArgumentException("Invalid pagination or sort");
        }
        var user = username == null ? null : userService.getActiveUser(username);

        var result = repository.findFeed(communityId, tagId, sort,
                PageRequest.of(page, size));
        return new PageDto<>(result.getContent().stream().map(value -> toDto(value, username)).toList(),
                page, size, result.hasNext());
    }

    @Transactional(readOnly = true)
    public PostDto getById(Long id, String username) {
        return toDto(getReadable(id, username), username);
    }

    public PostDto create(PostDto request, String username) {
        var user = userService.getActiveUser(username);
        if (request.getCommunity() == null || request.getCommunity().getId() == null) {
            throw new IllegalArgumentException("Community ID is required");
        }
        var community = communityService.getWritable(request.getCommunity().getId(), user.getId());
        var tagIds = new HashSet<Long>();
        if (request.getTags() != null) {
            for (var tag : request.getTags()) {
                if (tag == null || tag.getId() == null) {
                    throw new IllegalArgumentException("Tag ID is required");
                }
                tagIds.add(tag.getId());
            }
        }
        var tags = tagService.getActiveTags(tagIds);
        var status = PostStatus.APPROVED;
        var entityToSave = new PostEntity(
                null, user, community, request.getTitle(), request.getBody(),
                OffsetDateTime.now(), 0L, 0L,
                status, tags, false, uploadedFileService.getMediaForOwner(request.getMedia(), user.getId())
        );
        return toDto(repository.save(entityToSave), username);
    }

    public PostDto updateById(Long id, PostDto request, String username) {
        var user = userService.getActiveUser(username);
        var entity = getLockedEntity(id);
        if (!isStaff(user) && !entity.getAuthor().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (request.getCommunity() == null || request.getCommunity().getId() == null) {
            throw new IllegalArgumentException("Community ID is required");
        }
        var community = communityService.getWritable(request.getCommunity().getId(), entity.getAuthor().getId());
        var tagIds = new HashSet<Long>();
        if (request.getTags() != null) {
            for (var tag : request.getTags()) {
                if (tag == null || tag.getId() == null) {
                    throw new IllegalArgumentException("Tag ID is required");
                }
                tagIds.add(tag.getId());
            }
        }
        var tags = request.getTags() == null ? entity.getTags() : tagService.getActiveTags(tagIds);
        var status = PostStatus.APPROVED;
        var entityToSave = new PostEntity(
                entity.getId(),
                entity.getAuthor(),
                community,
                request.getTitle(),
                request.getBody(),
                entity.getCreatedAt(),
                entity.getUpvoteCount(),
                entity.getDownvoteCount(),
                status,
                tags,
                entity.getIsDeleted(),
                request.getMedia() == null ? entity.getMedia() :
                uploadedFileService.getMediaForOwner(request.getMedia(), entity.getAuthor().getId())
        );
        return toDto(repository.save(entityToSave), username);
    }

    public PostDto deleteById(Long id, String username) {
        var user = userService.getActiveUser(username);
        var entity = getLockedEntity(id);
        if (!isStaff(user) && !entity.getAuthor().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        entity.setIsDeleted(true);
        return toDto(repository.save(entity), username);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public PostDto finalDeleteById(Long id) {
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
                .orElse(new PostVoteEntity(entity, user, 0));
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

    private PostEntity getLockedEntity(Long id) {
        return repository.findLockedById(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private PostEntity getEntity(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID is required");
        }
        return repository.findByIdAndIsDeletedFalse(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));
    }

    private boolean isStaff(UserEntity user) {
        return user != null && user.getRoles() != null && user.getRoles().stream()
                .anyMatch(role -> !Boolean.TRUE.equals(role.getIsDeleted()) &&
                        ("ROLE_ADMIN".equals(role.getName()) || "ROLE_MODERATOR".equals(role.getName())));
    }

    @Transactional(readOnly = true)
    public PostEntity getReadable(Long id, String username) {
        var user = username == null ? null : userService.getActiveUser(username);
        var entity = getEntity(id);
        if (Boolean.TRUE.equals(entity.getCommunity().getIsDeleted()) ||
                Boolean.TRUE.equals(entity.getAuthor().getIsDeleted())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found");
        }
        return entity;
    }

    private PostDto toDto(PostEntity entity, String username) {
        return new PostDto(
                entity.getId(),
                profileService.getAuthor(entity.getAuthor()),
                communityService.toDto(entity.getCommunity()),
                entity.getTitle(),
                entity.getBody(),
                entity.getCreatedAt(),
                entity.getUpvoteCount(),
                entity.getDownvoteCount(),
                entity.getStatus(),
                entity.getTags() == null ? List.of() : new ArrayList<>(entity.getTags()),
                entity.getIsDeleted(),
                entity.getMedia() == null ? List.of() : new ArrayList<>(entity.getMedia()),
                username == null ? 0 : voteRepository.findByTargetIdAndUserIdAndIsDeletedFalse(entity.getId(),
                        userService.getActiveUser(username).getId()).map(value -> value.getValue()).orElse(0),
                entity.getUpvoteCount() - entity.getDownvoteCount(),
                commentRepository.countByPostIdAndIsDeletedFalseAndAuthorIsDeletedFalse(entity.getId())
        );
    }
}

