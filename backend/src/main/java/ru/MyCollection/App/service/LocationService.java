package ru.MyCollection.App.service;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.MyCollection.App.model.LocationEntity;
import ru.MyCollection.App.repository.LocationRepository;
import java.util.Optional;

@Service
@Transactional
@AllArgsConstructor
public class LocationService {
    private final LocationRepository repository;

    @Transactional(readOnly = true)
    public Optional<LocationEntity> findById(Long id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }
}
