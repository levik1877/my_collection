package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.CountryEntity;

public interface CountryRepository extends JpaRepository<CountryEntity, Long> {
    java.util.Optional<CountryEntity> findByName(String name);
    java.util.Optional<CountryEntity> findFirstByNameIgnoreCaseAndIsDeletedFalse(String name);
}
