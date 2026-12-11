package ru.MyCollection.App.service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.MyCollection.App.dto.CityDto;
import ru.MyCollection.App.model.CityEntity;
import ru.MyCollection.App.repository.CityRepository;
import ru.MyCollection.App.repository.CountryRepository;

import java.util.List;

@Service
@Transactional
@AllArgsConstructor
public class CityService {
    private final CityRepository repository;
    private final CountryRepository countryRepository;

    @Transactional(readOnly = true)
    public List<CityDto> findAllCities() {
        return repository.findAllByIsDeletedFalse().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public CityDto getCityById(Long id) {
        return toDto(getCity(id));
    }

    @Transactional
    public CityDto createCity(CityDto cityToCreate) {

        var entityToSave = new CityEntity(
                null,
                countryRepository.findByIdAndIsDeletedFalse(cityToCreate.getCountry().getId())
                        .orElseThrow(() -> new EntityNotFoundException(
                                "Not found country by id = " + cityToCreate.getCountry().getId()
                        )),
                cityToCreate.getName(),
                false
        );
        return toDto(repository.save(entityToSave));
    }

    @Transactional
    public CityDto updateCityById(
            Long id,
            CityDto cityToUpdate
    ) {
        var cityEntity = getCity(id);

        var cityToSave = new CityEntity(
                cityEntity.getId(),
                countryRepository.findByIdAndIsDeletedFalse(cityToUpdate.getCountry().getId())
                        .orElseThrow(() -> new EntityNotFoundException(
                                "Not found country by id = " + cityToUpdate.getCountry().getId()
                        )),
                cityToUpdate.getName(),
                cityToUpdate.getIsDeleted() == null ?
                        cityEntity.getIsDeleted() : cityToUpdate.getIsDeleted()
        );
        return toDto(repository.save(cityToSave));
    }

    @Transactional
    public CityDto deleteCityById(Long id) {
        var cityEntity = getCity(id);
        cityEntity.setIsDeleted(true);
        return toDto(repository.save(cityEntity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public CityDto finalDeleteCityById(Long id) {
        var cityEntity = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        repository.delete(cityEntity);
        return toDto(cityEntity);
    }

    private CityEntity getCity(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id can't be null");
        }
        return repository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Not found city by id = " + id
                ));
    }

    private CityDto toDto(CityEntity cityEntity) {
        return new CityDto(
                cityEntity.getId(),
                cityEntity.getCountry(),
                cityEntity.getName(),
                cityEntity.getIsDeleted()
        );
    }
}

