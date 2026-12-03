package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.LocationEntity;

public interface LocationRepository extends JpaRepository<LocationEntity, Long> {
    java.util.Optional<LocationEntity> findFirstByCountryIdAndCityId(Long countryId, Long cityId);
}
