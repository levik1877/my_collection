package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.CommentEntity;

public interface CommentRepository extends JpaRepository<CommentEntity, Long> {
}

