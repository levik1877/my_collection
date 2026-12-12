package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.LocationEntity;

import java.util.Optional;
import java.util.List;

public interface LocationRepository extends JpaRepository<LocationEntity, Long> {
    Optional<LocationEntity> findByIdAndIsDeletedFalse(Long id);
    List<LocationEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);
    Optional<LocationEntity> findFirstByCountryIdAndCityIdAndIsDeletedFalse(Long countryId, Long cityId);
}
