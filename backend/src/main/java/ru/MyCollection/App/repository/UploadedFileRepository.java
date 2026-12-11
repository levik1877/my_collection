package ru.MyCollection.App.repository;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.UploadedFileEntity;

public interface UploadedFileRepository extends JpaRepository<UploadedFileEntity, Long> {
    Optional<UploadedFileEntity> findByIdAndIsDeletedFalse(Long id);
    List<UploadedFileEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

}