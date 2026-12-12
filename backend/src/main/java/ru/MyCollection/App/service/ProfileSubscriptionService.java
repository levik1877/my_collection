package ru.MyCollection.App.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import ru.MyCollection.App.model.ProfileSubscriptionEntity;
import ru.MyCollection.App.model.ProfileEntity;
import ru.MyCollection.App.dto.ProfileSubscriptionDto;
import ru.MyCollection.App.repository.ProfileSubscriptionRepository;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
@PreAuthorize("isAuthenticated()")
public class ProfileSubscriptionService {
    private final ProfileSubscriptionRepository repository;
    private final UserService userService;
    private final ProfileService profileService;
    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<ProfileSubscriptionDto> findAll(String username) {
        var user = userService.getActiveUser(username);
        return repository.findAllByUserIdAndIsDeletedFalse(user.getId()).stream()
                .filter(s -> !Boolean.TRUE.equals(s.getProfile().getIsDeleted()) &&
                        !Boolean.TRUE.equals(s.getProfile().getOwner().getIsDeleted()))
                .map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ProfileSubscriptionDto getById(Long id, String username) {
        return toDto(getOwned(id, username));
    }

    public ProfileSubscriptionDto create(ProfileSubscriptionDto request, String username) {
        var user = userService.getActiveUser(username);
        entityManager.lock(user, LockModeType.PESSIMISTIC_WRITE);
        var profile = profileService.getProfileById(request.getProfileId());
        if (Boolean.TRUE.equals(profile.getOwner().getIsDeleted())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (profile.getOwner().getId().equals(user.getId())) {
            throw new IllegalArgumentException("Cannot subscribe to your own profile");
        }
        var previous = repository.findByUserIdAndProfileId(user.getId(), profile.getId()).orElse(null);
        if (previous != null && !Boolean.TRUE.equals(previous.getIsDeleted())) {
            return toDto(previous);
        }
        var saved = repository.save(new ProfileSubscriptionEntity(
                previous == null ? null : previous.getId(), user,
                entityManager.getReference(ProfileEntity.class, profile.getId()),
                OffsetDateTime.now(), false));
        profileService.changeSubscriberCount(profile.getId(), 1);
        return toDto(saved);
    }

    public ProfileSubscriptionDto deleteById(Long id, String username) {
        repository.findByIdForUpdate(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var entity = getOwned(id, username);
        entity.setIsDeleted(true);
        profileService.changeSubscriberCount(entity.getProfile().getId(), -1);
        return toDto(repository.save(entity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public ProfileSubscriptionDto finalDeleteById(Long id) {
        var entity = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var result = toDto(entity);
        if (!Boolean.TRUE.equals(entity.getIsDeleted())) {
            profileService.changeSubscriberCount(entity.getProfile().getId(), -1);
        }
        repository.delete(entity);
        return result;
    }

    private ProfileSubscriptionEntity getOwned(Long id, String username) {
        var user = userService.getActiveUser(username);
        var entity = repository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!entity.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return entity;
    }

    private ProfileSubscriptionDto toDto(ProfileSubscriptionEntity entity) {
        return new ProfileSubscriptionDto(entity.getId(), entity.getUser().getId(),
                entity.getProfile().getId(), entity.getSubscribeAt(), entity.getIsDeleted(),
                profileService.getSubscriptionProfile(entity.getProfile()));
    }
}
