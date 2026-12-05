package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.FileTypeEntity;

import java.util.Optional;

public interface FileTypeRepository extends JpaRepository<FileTypeEntity, Long> {
    Optional<FileTypeEntity> findByExtension(String extension);
}
