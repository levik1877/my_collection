package ru.MyCollection.App.repository;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.CityEntity;

import java.util.Optional;

public interface CityRepository extends JpaRepository<CityEntity, Long> {
    Optional<CityEntity> findByIdAndIsDeletedFalse(Long id);
    List<CityEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

    Optional<CityEntity> findFirstByCountryIdAndNameIgnoreCaseAndIsDeletedFalse(Long countryId, String name);
}
