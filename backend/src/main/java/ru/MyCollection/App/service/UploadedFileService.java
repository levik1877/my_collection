package ru.MyCollection.App.service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Optional;

import ru.MyCollection.App.model.entityEnums.FileCategory;
import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import ru.MyCollection.App.dto.CreateUploadedFileDto;
import ru.MyCollection.App.dto.UploadedFileDto;
import ru.MyCollection.App.model.UploadedFileEntity;
import ru.MyCollection.App.repository.LocalFileStorageRepository;
import ru.MyCollection.App.repository.UploadedFileRepository;
import ru.MyCollection.App.repository.UserRepository;
import ru.MyCollection.App.repository.FileTypeRepository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;

@Service
@AllArgsConstructor
@Transactional
public class UploadedFileService {
    private final LocalFileStorageRepository localFileStorageRepository;
    private final UploadedFileRepository repository;
    private final UserRepository userRepository;
    private final FileTypeRepository fileTypeRepository;

    @Transactional(readOnly = true)
    public Optional<UploadedFileEntity> findById(Long id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }

    @Transactional(readOnly = true)
    public List<UploadedFileEntity> getMediaForOwner(
            Collection<UploadedFileEntity> media, Long ownerId
    ) {
        if (media == null) {
            return List.of();
        }
        var result = new ArrayList<UploadedFileEntity>();
        var ids = new HashSet<Long>();
        for (var file : media) {
            if (file == null || file.getId() == null) {
                throw new IllegalArgumentException("File ID is required");
            }
            if (ids.add(file.getId())) {
                result.add(repository.findByIdAndIsDeletedFalse(file.getId())
                        .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()) &&
                                value.getUploader().getId().equals(ownerId))
                        .orElseThrow(() -> new IllegalArgumentException("Invalid attachment")));
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<UploadedFileDto> findAllUploadedFiles() {
        return repository.findAllByIsDeletedFalse().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public UploadedFileDto getUploadedFileById(Long id) {
        return toDto(getUploadedFile(id));
    }

    @Transactional(rollbackFor = IOException.class)
    public UploadedFileDto createUploadedFile(CreateUploadedFileDto fileToCreate) throws IOException {
        var file = fileToCreate.getFile();
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File can't be empty");
        }
        var originalName = file.getOriginalFilename();
        if (originalName == null) {
            throw new IllegalArgumentException("File name can't be null");
        }
        var name = originalName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        if (name.isBlank() || name.length() > 255) {
            throw new IllegalArgumentException("Invalid file name");
        }
        var dotIndex = name.lastIndexOf('.');
        if (dotIndex <= 0 || dotIndex == name.length() - 1) {
            throw new IllegalArgumentException("File extension is required");
        }
        var extension = name.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        var type = fileTypeRepository.findByExtensionAndIsDeletedFalse(extension)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new EntityNotFoundException("Not found file type = " + extension));
        if (fileToCreate.getUploaderId() == null) {
            throw new IllegalArgumentException("Uploader ID can't be null");
        }
        var uploader = userRepository.findByIdAndIsDeletedFalse(fileToCreate.getUploaderId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Not found user by id = " + fileToCreate.getUploaderId()
                ));
        var uri = localFileStorageRepository.save(file);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    try {
                        localFileStorageRepository.delete(uri);
                    } catch (IOException exception) {
                        throw new UncheckedIOException(exception);
                    }
                }
            }
        });
        var entityToSave = new UploadedFileEntity(
                null,
                uploader,
                uri,
                name,
                type,
                file.getSize(),
                OffsetDateTime.now(),
                false
        );
        return toDto(repository.save(entityToSave));
    }

    @Transactional
    public UploadedFileDto updateUploadedFileById(
            Long id,
            UploadedFileDto fileToUpdate
    ) {
        var fileEntity = getUploadedFile(id);
        var fileToSave = new UploadedFileEntity(
                fileEntity.getId(),
                fileEntity.getUploader(),
                fileEntity.getUri(),
                fileToUpdate.getName(),
                fileEntity.getType(),
                fileEntity.getSizeByte(),
                fileEntity.getCreatedAt(),
                fileEntity.getIsDeleted()
        );
        return toDto(repository.save(fileToSave));
    }

    @Transactional
    public UploadedFileDto deleteUploadedFileById(Long id) {
        var fileEntity = getUploadedFile(id);
        fileEntity.setIsDeleted(true);
        return toDto(repository.save(fileEntity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UploadedFileDto finalDeleteUploadedFileById(Long id) {
        var fileEntity = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var result = toDto(fileEntity);
        repository.delete(fileEntity);
        repository.flush();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    localFileStorageRepository.delete(fileEntity.getUri());
                } catch (IOException exception) {
                    throw new UncheckedIOException("Database record deleted, but file cleanup failed", exception);
                }
            }
        });
        return result;
    }

    private UploadedFileEntity getUploadedFile(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id can't be null");
        }
        return repository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Not found file by id = " + id
                ));
    }

    private UploadedFileDto toDto(UploadedFileEntity fileEntity) {
        return new UploadedFileDto(
                fileEntity.getId(),
                fileEntity.getUploader(),
                fileEntity.getUri(),
                fileEntity.getName(),
                fileEntity.getType(),
                fileEntity.getSizeByte(),
                fileEntity.getCreatedAt(),
                fileEntity.getIsDeleted()
        );
    }
    @Transactional(readOnly = true)
    public UploadedFileEntity getImageForOwner(Long id, Long ownerId) {
        return repository.findByIdAndIsDeletedFalse(id)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()) &&
                        value.getUploader().getId().equals(ownerId) &&
                        value.getType().getCategory() == FileCategory.IMAGE)
                .orElseThrow(() -> new IllegalArgumentException("Invalid image"));
    }
}
