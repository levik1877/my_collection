package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.PostEntity;

public interface PostRepository extends JpaRepository<PostEntity, Long> {
}

