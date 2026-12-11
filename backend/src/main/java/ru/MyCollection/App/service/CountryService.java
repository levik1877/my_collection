package ru.MyCollection.App.service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.MyCollection.App.dto.CountryDto;
import ru.MyCollection.App.model.CountryEntity;
import ru.MyCollection.App.repository.CountryRepository;
import ru.MyCollection.App.repository.UploadedFileRepository;

import java.util.List;

@Service
@Transactional
@AllArgsConstructor
public class CountryService {
    private final CountryRepository repository;
    private final UploadedFileRepository uploadedFileRepository;

    @Transactional(readOnly = true)
    public List<CountryDto> findAllCountries() {
        return repository.findAllByIsDeletedFalse().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public CountryDto getCountryById(Long id) {
        return toDto(getCountry(id));
    }

    @Transactional
    public CountryDto createCountry(CountryDto countryToCreate) {
        if (repository.findByName(countryToCreate.getName()).isPresent()) {
            throw new IllegalArgumentException("Country name already used: " + countryToCreate.getName());
        }

        var entityToSave = new CountryEntity(
                null,
                countryToCreate.getName(),
                countryToCreate.getIconFile() == null ? null :
                        uploadedFileRepository.findByIdAndIsDeletedFalse(countryToCreate.getIconFile().getId())
                                .orElseThrow(() -> new EntityNotFoundException(
                                        "Not found file by id = " + countryToCreate.getIconFile().getId()
                                )),
                false
        );
        return toDto(repository.save(entityToSave));
    }

    @Transactional
    public CountryDto updateCountryById(
            Long id,
            CountryDto countryToUpdate
    ) {
        var countryEntity = getCountry(id);
        if (!countryToUpdate.getName().equals(countryEntity.getName()) &&
                repository.findByName(countryToUpdate.getName()).isPresent()) {
            throw new IllegalArgumentException("Country name already used: " + countryToUpdate.getName());
        }

        var countryToSave = new CountryEntity(
                countryEntity.getId(),
                countryToUpdate.getName(),
                countryToUpdate.getIconFile() == null ? null :
                        uploadedFileRepository.findByIdAndIsDeletedFalse(countryToUpdate.getIconFile().getId())
                                .orElseThrow(() -> new EntityNotFoundException(
                                        "Not found file by id = " + countryToUpdate.getIconFile().getId()
                                )),
                countryToUpdate.getIsDeleted() == null ?
                        countryEntity.getIsDeleted() : countryToUpdate.getIsDeleted()
        );
        return toDto(repository.save(countryToSave));
    }

    @Transactional
    public CountryDto deleteCountryById(Long id) {
        var countryEntity = getCountry(id);
        countryEntity.setIsDeleted(true);
        return toDto(repository.save(countryEntity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public CountryDto finalDeleteCountryById(Long id) {
        var countryEntity = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        repository.delete(countryEntity);
        return toDto(countryEntity);
    }

    private CountryEntity getCountry(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id can't be null");
        }
        return repository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Not found country by id = " + id
                ));
    }

    private CountryDto toDto(CountryEntity countryEntity) {
        return new CountryDto(
                countryEntity.getId(),
                countryEntity.getName(),
                countryEntity.getIconFile(),
                countryEntity.getIsDeleted()
        );
    }
}

