package ru.MyCollection.App.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.SalesCollectionEntity;

public interface SalesCollectionRepository extends JpaRepository<SalesCollectionEntity, Long> {
    boolean existsByCollectionId(Long id);
}

