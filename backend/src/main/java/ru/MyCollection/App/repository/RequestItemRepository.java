package ru.MyCollection.App.repository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.entityEnums.RequestStatus;
import ru.MyCollection.App.model.RequestItemEntity;

public interface RequestItemRepository extends JpaRepository<RequestItemEntity, Long> {
    List<RequestItemEntity> findAllBySalesItemIdAndIsDeletedFalse(Long id);
    Optional<RequestItemEntity> findByIdAndIsDeletedFalse(Long id);
    List<RequestItemEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

    boolean existsBySalesItemIdAndStatusAndIsDeletedFalse(Long id, RequestStatus status);
}

