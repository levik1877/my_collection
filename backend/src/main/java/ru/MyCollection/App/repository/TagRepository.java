package ru.MyCollection.App.repository;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.TagEntity;
import java.util.List;

public interface TagRepository extends JpaRepository<TagEntity, Long> {
    Optional<TagEntity> findFirstByNameIgnoreCaseOrderByIdAsc(String name);
    Optional<TagEntity> findByIdAndIsDeletedFalse(Long id);
    List<TagEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

    List<TagEntity> findAllByIsDeletedFalseAndNameContainingIgnoreCaseOrderByNameAsc(String name);
}

