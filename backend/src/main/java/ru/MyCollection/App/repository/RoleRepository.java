package ru.MyCollection.App.repository;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.RoleEntity;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<RoleEntity, Long> {
    Optional<RoleEntity> findByNameAndIsDeletedFalse(String value);
    Optional<RoleEntity> findByIdAndIsDeletedFalse(Long id);
    List<RoleEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

    Optional<RoleEntity> findByName(String name);
}
