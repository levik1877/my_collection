package ru.MyCollection.App.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.MyCollection.App.repository.ProfileRepository;

@Service
@RequiredArgsConstructor
public class ReputationService {
    private final ProfileRepository repository;

    @Transactional
    public void change(Long userId, int delta) {
        if (delta == 0) {
            return;
        }
        repository.findFirstByOwnerIdAndIsDeletedFalseOrderByIdDescForReputation(userId)
                .ifPresent(profile -> {
                    if (!Boolean.TRUE.equals(profile.getOwner().getIsDeleted())) {
                        profile.setReputation(Math.addExact(
                                profile.getReputation() == null ? 0 : profile.getReputation(), delta));
                        repository.save(profile);
                    }
                });
    }
}
