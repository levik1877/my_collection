package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.ItemEntity;

public interface ItemRepository extends JpaRepository<ItemEntity, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from ItemEntity e where e.id = :id")
    java.util.Optional<ItemEntity> findByIdForUpdate(
            @org.springframework.data.repository.query.Param("id") Long id
    );
}
