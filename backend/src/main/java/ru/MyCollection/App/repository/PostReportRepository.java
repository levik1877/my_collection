package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.PostReportEntity;

public interface PostReportRepository extends JpaRepository<PostReportEntity, Long> {
}

