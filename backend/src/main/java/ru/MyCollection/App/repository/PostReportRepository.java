package ru.MyCollection.App.repository;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.PostReportEntity;

public interface PostReportRepository extends JpaRepository<PostReportEntity, Long> {
    Optional<PostReportEntity> findByIdAndIsDeletedFalse(Long id);
    List<PostReportEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

}

