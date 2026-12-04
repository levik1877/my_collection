package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.CityEntity;

import java.util.Optional;

public interface CityRepository extends JpaRepository<CityEntity, Long> {
    Optional<CityEntity> findFirstByCountryIdAndNameIgnoreCaseAndIsDeletedFalse(Long countryId, String name);
}
