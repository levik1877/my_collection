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
        if (bans.findAllByUserIdAndIsDeletedFalseOrderByBannedAtDesc(user.getId()).stream()
                .anyMatch(ban -> ban.getStatus() == BanStatus.BANNED &&
                        (ban.getTime() == null || ban.getTime().isAfter(now)))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is banned");
        }
        return new User(user.getUsername(), user.getPasswordHash(), user.getRoles().stream()
                .filter(role -> !Boolean.TRUE.equals(role.getIsDeleted()))
                .map(role -> new SimpleGrantedAuthority(role.getName())).toList());
    }
}
