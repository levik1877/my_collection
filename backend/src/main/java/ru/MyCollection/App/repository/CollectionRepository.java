package ru.MyCollection.App.repository;

import jakarta.persistence.LockModeType;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.MyCollection.App.model.CollectionEntity;

import java.util.Optional;

public interface CollectionRepository extends JpaRepository<CollectionEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from CollectionEntity e where e.id = :id")
    Optional<CollectionEntity> findByIdForUpdate(
            @Param("id") Long id
    );
}
