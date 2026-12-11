package ru.MyCollection.App.repository;
import java.util.List;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.UserEntity;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByEmailAndIsDeletedFalse(String value);
    Optional<UserEntity> findByUsernameAndIsDeletedFalse(String value);
    Optional<UserEntity> findByIdAndIsDeletedFalse(Long id);
    List<UserEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

    Optional<UserEntity> findByUsername(String username);
    Optional<UserEntity> findByEmail(String email);
}
