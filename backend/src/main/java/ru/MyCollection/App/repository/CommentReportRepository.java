package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.CommentReportEntity;

public interface CommentReportRepository extends JpaRepository<CommentReportEntity, Long> {
}

