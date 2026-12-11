package ru.MyCollection.App.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.entityEnums.RequestStatus;
import ru.MyCollection.App.model.RequestCollectionEntity;

public interface RequestCollectionRepository extends JpaRepository<RequestCollectionEntity, Long> {
    boolean existsBySalesCollectionIdAndStatusAndIsDeletedFalse(Long id, RequestStatus status);
}

