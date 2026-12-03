package ru.MyCollection.App.controller;

import lombok.RequiredArgsConstructor;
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
    public record LocationOption(Long id, String country, String city) {}
    public record LocationInput(Long cityId) {}

    @PostMapping("/locations")
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public LocationOption resolve(@RequestBody LocationInput input) {
        var city = cities.findById(input.cityId() == null ? -1L : input.cityId())
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()) && !Boolean.TRUE.equals(value.getCountry().getIsDeleted()))
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Invalid city"));
        var country = city.getCountry();
        var location = locations.findFirstByCountryIdAndCityId(country.getId(), city.getId())
                .orElseGet(() -> locations.save(new ru.MyCollection.App.model.LocationEntity(null, country, city)));
        return new LocationOption(location.getId(), country.getName(), city.getName());
    }

    @GetMapping("/locations")
    @Transactional(readOnly = true)
    public List<LocationOption> list() {
        return cities.findAll().stream()
                .filter(value -> !Boolean.TRUE.equals(value.getCountry().getIsDeleted()) &&
                        !Boolean.TRUE.equals(value.getIsDeleted()))
                .map(value -> new LocationOption(value.getId(), value.getCountry().getName(), value.getName()))
                .sorted(Comparator.comparing(LocationOption::country).thenComparing(LocationOption::city))
                .toList();
    }
}
