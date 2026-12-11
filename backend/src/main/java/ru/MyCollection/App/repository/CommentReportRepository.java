package ru.MyCollection.App.repository;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.CommentReportEntity;

public interface CommentReportRepository extends JpaRepository<CommentReportEntity, Long> {
    Optional<CommentReportEntity> findByIdAndIsDeletedFalse(Long id);
    List<CommentReportEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

}

