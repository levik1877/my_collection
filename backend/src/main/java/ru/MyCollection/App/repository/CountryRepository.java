package ru.MyCollection.App.repository;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.CountryEntity;

import java.util.Optional;

public interface CountryRepository extends JpaRepository<CountryEntity, Long> {
    Optional<CountryEntity> findByNameAndIsDeletedFalse(String value);
    Optional<CountryEntity> findByIdAndIsDeletedFalse(Long id);
    List<CountryEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

    Optional<CountryEntity> findByName(String name);
    Optional<CountryEntity> findFirstByNameIgnoreCaseAndIsDeletedFalse(String name);
}
