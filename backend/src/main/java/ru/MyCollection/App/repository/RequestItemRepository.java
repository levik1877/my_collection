package ru.MyCollection.App.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.RequestItemEntity;

public interface RequestItemRepository extends JpaRepository<RequestItemEntity, Long> {
    boolean existsBySalesItemId(Long id);
}

