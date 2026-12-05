package ru.MyCollection.App.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import lombok.RequiredArgsConstructor;
import ru.MyCollection.App.dto.LocationOptionDto;
import ru.MyCollection.App.dto.LocationInputDto;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ru.MyCollection.App.repository.LocationRepository;
import java.util.Comparator;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class LocationController {
    private final LocationRepository locations;
    private final ru.MyCollection.App.repository.CountryRepository countries;
    private final ru.MyCollection.App.repository.CityRepository cities;

    @PostMapping("/locations")
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public ResponseEntity<LocationOptionDto> resolve(@RequestBody LocationInputDto input) {
        var city = cities.findById(input.getCityId() == null ? -1L : input.getCityId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()) && !Boolean.TRUE.equals(value.getCountry().getIsDeleted()))
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Invalid city"));
        var country = city.getCountry();
        var location = locations.findFirstByCountryIdAndCityId(country.getId(), city.getId())
                .orElseGet(() -> locations.save(new ru.MyCollection.App.model.LocationEntity(null, country, city)));

        return ResponseEntity.status(HttpStatus.OK).body(new LocationOptionDto(
                location.getId(),
                country.getName(),
                city.getName()
        ));
    }

    @GetMapping("/locations")
    @Transactional(readOnly = true)
    public ResponseEntity<List<LocationOptionDto>> list() {
        return ResponseEntity.status(HttpStatus.OK).body(cities.findAll().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getCountry().getIsDeleted()) &&
                        !Boolean.TRUE.equals(value.getIsDeleted()))
                .map(value -> new LocationOptionDto(
                        value.getId(),
                        value.getCountry().getName(),
                        value.getName()
                ))
                .sorted(Comparator.comparing(LocationOptionDto::getCountry)
                .thenComparing(LocationOptionDto::getCity))
                .toList());
    }
}
