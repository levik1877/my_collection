package ru.MyCollection.App.service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.Set;
import java.util.ArrayList;
import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.MyCollection.App.dto.TagDto;
import ru.MyCollection.App.model.TagEntity;
import ru.MyCollection.App.repository.TagRepository;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
@AllArgsConstructor
public class TagService {
    private final TagRepository repository;

    @Transactional(readOnly = true)
    public List<TagDto> findAllTags() {
        return repository.findAllByIsDeletedFalse().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<TagDto> searchTags(String name) {
        if (name == null) {
            throw new IllegalArgumentException("Name can't be null");
        }
        return repository.findAllByIsDeletedFalseAndNameContainingIgnoreCaseOrderByNameAsc(name)
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public Optional<TagEntity> findById(Long id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }

    @Transactional(readOnly = true)
    public TagDto getTagById(Long id) {
        return toDto(getTag(id));
    }

    @Transactional
    public TagDto createTag(TagDto tagToCreate) {
        if (tagToCreate.getName() == null || tagToCreate.getName().contains("#")) throw new IllegalArgumentException("Tag name must not contain #");
        var entityToSave = new TagEntity(
                null,
                tagToCreate.getName(),
                false
        );
        return toDto(repository.save(entityToSave));
    }

    @Transactional
    public TagDto updateTagById(
            Long id,
            TagDto tagToUpdate
    ) {
        if (tagToUpdate.getName() == null || tagToUpdate.getName().contains("#")) throw new IllegalArgumentException("Tag name must not contain #");
        var tagEntity = getTag(id);
        var tagToSave = new TagEntity(
                tagEntity.getId(),
                tagToUpdate.getName(),
                tagToUpdate.getIsDeleted() == null ? tagEntity.getIsDeleted() : tagToUpdate.getIsDeleted()
        );
        return toDto(repository.save(tagToSave));
    }

    @Transactional
    public TagDto deleteTagById(Long id) {
        var tagEntity = getTag(id);
        tagEntity.setIsDeleted(true);
        return toDto(repository.save(tagEntity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public TagDto finalDeleteTagById(Long id) {
        var tagEntity = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        repository.delete(tagEntity);
        return toDto(tagEntity);
    }

    private TagEntity getTag(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id can't be null");
        }
        return repository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Not found tag by id = " + id
                ));
    }

    private TagDto toDto(TagEntity tagEntity) {
        return new TagDto(
                tagEntity.getId(),
                tagEntity.getName(),
                tagEntity.getIsDeleted()
        );
    }
    @Transactional(readOnly = true)
    public List<TagEntity> getActiveTags(Set<Long> ids) {
        var tags = new ArrayList<TagEntity>();
        if (ids != null) {
            for (var id : ids) {
                tags.add(repository.findByIdAndIsDeletedFalse(id)
                        .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                        .orElseThrow(() -> new IllegalArgumentException("Unknown or deleted tag")));
            }
        }
        return tags;
    }
}
