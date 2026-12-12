package ru.MyCollection.App.security.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import ru.MyCollection.App.repository.UserRepository;
import ru.MyCollection.App.repository.BanRepository;
import ru.MyCollection.App.model.entityEnums.BanStatus;
import ru.MyCollection.App.model.UserEntity;
import ru.MyCollection.App.dto.BanDto;
import ru.MyCollection.App.exception.BannedException;
import java.util.List;
import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class SessionAccessService {
    private final UserRepository users;
    private final BanRepository bans;

    @Transactional(readOnly = true)
    public UserDetails load(String username) {
        var user = users.findByUsernameAndIsDeletedFalse(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        var now = OffsetDateTime.now();
        var activeBan = bans.findAllByUserIdAndIsDeletedFalseOrderByBannedAtDesc(user.getId()).stream()
                .filter(ban -> ban.getStatus() == BanStatus.BANNED &&
                        (ban.getTime() == null || ban.getTime().isAfter(now)))
                .findFirst().orElse(null);
        if (activeBan != null) {
            throw new BannedException(new BanDto(activeBan.getId(), sessionUser(user), activeBan.getMessage(),
                    activeBan.getTime(), sessionUser(activeBan.getModerator()), activeBan.getBannedAt(),
                    false, activeBan.getStatus(), activeBan.getPostReport() == null ? null : activeBan.getPostReport().getId(),
                    activeBan.getCommentReport() == null ? null : activeBan.getCommentReport().getId()));
        }
        return new User(user.getUsername(), user.getPasswordHash(), user.getRoles().stream()
                .filter(role -> !Boolean.TRUE.equals(role.getIsDeleted()))
                .map(role -> new SimpleGrantedAuthority(role.getName())).toList());
    }
    private UserEntity sessionUser(UserEntity user) {
        return user == null ? null : new UserEntity(user.getId(), List.of(), user.getUsername(),
                null, null, null, null, null, null, false);
    }
}
