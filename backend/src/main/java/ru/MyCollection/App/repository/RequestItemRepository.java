package ru.MyCollection.App.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.entityEnums.RequestStatus;
import ru.MyCollection.App.model.RequestItemEntity;

public interface RequestItemRepository extends JpaRepository<RequestItemEntity, Long> {
    boolean existsBySalesItemIdAndStatusAndIsDeletedFalse(Long id, RequestStatus status);
}

