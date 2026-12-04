package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.TagEntity;
import java.util.List;

public interface TagRepository extends JpaRepository<TagEntity, Long> {
    List<TagEntity> findAllByIsDeletedFalseAndNameContainingIgnoreCaseOrderByNameAsc(String name);
}

