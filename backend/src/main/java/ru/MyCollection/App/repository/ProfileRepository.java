package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.ProfileEntity;

public interface ProfileRepository  extends JpaRepository<ProfileEntity, Long> {
    boolean existsByAvatarFileIdAndIsDeletedFalse(Long id);
    boolean existsByCoverFileIdAndIsDeletedFalse(Long id);
    java.util.Optional<ProfileEntity> findFirstByOwnerIdAndIsDeletedFalseOrderByIdDesc(Long ownerId);
}
