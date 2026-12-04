package ru.MyCollection.App.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.SalesItemEntity;

public interface SalesItemRepository extends JpaRepository<SalesItemEntity, Long> {
    boolean existsByItemId(Long id);
}

