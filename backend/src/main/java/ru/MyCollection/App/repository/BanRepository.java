package ru.MyCollection.App.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.BanEntity;
import java.util.List;
import java.util.Optional;

public interface BanRepository extends JpaRepository<BanEntity, Long> {
    Optional<BanEntity> findByIdAndIsDeletedFalse(Long id);
    List<BanEntity> findAllByIsDeletedFalse();
    List<BanEntity> findAllByUserIdAndIsDeletedFalseOrderByBannedAtDesc(Long userId);
    boolean existsByIdAndIsDeletedFalse(Long id);
}
