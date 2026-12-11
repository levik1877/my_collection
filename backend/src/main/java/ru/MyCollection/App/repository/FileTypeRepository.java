package ru.MyCollection.App.repository;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.FileTypeEntity;

import java.util.Optional;

public interface FileTypeRepository extends JpaRepository<FileTypeEntity, Long> {
    Optional<FileTypeEntity> findByExtensionAndIsDeletedFalse(String value);
    Optional<FileTypeEntity> findByIdAndIsDeletedFalse(Long id);
    List<FileTypeEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

    Optional<FileTypeEntity> findByExtension(String extension);
}
