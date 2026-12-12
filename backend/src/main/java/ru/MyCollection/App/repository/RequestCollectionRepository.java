package ru.MyCollection.App.repository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.entityEnums.RequestStatus;
import ru.MyCollection.App.model.RequestCollectionEntity;

public interface RequestCollectionRepository extends JpaRepository<RequestCollectionEntity, Long> {
    List<RequestCollectionEntity> findAllBySalesCollectionIdAndIsDeletedFalse(Long id);
    Optional<RequestCollectionEntity> findByIdAndIsDeletedFalse(Long id);
    List<RequestCollectionEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

    boolean existsBySalesCollectionIdAndStatusAndIsDeletedFalse(Long id, RequestStatus status);
}

