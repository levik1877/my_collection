package ru.MyCollection.App.service;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;
import ru.MyCollection.App.model.BanEntity;
import ru.MyCollection.App.model.PostReportEntity;
import ru.MyCollection.App.model.CommentReportEntity;
import ru.MyCollection.App.dto.BanDto;
import ru.MyCollection.App.repository.BanRepository;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.ArrayList;
import ru.MyCollection.App.model.entityEnums.BanStatus;
import ru.MyCollection.App.repository.UserRepository;
import ru.MyCollection.App.repository.RoleRepository;

@Service
@Transactional
@AllArgsConstructor
public class BanService {
    private final BanRepository repository;
    private final PostReportService postReportService;
    private final CommentReportService commentReportService;
    private final UserService userService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public List<BanDto> findAll(String username) {
        userService.getActiveUser(username);
        return repository.findAllByIsDeletedFalse().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public BanDto getById(Long id, String username) {
        userService.getActiveUser(username);
        return toDto(getEntity(id));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public BanDto create(BanDto request, String username) {
        var moderator = userService.getActiveUser(username);
        if (request.getUser() == null || request.getUser().getId() == null) {
            throw new IllegalArgumentException("User ID is required");
        }
        var user = userService.findById(request.getUser().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        var now = OffsetDateTime.now();
        if (request.getTime() != null && !request.getTime().isAfter(now)) {
            throw new IllegalArgumentException("Ban expiration must be in the future");
        }
        var saved = repository.save(new BanEntity(
                null, user, request.getMessage(), request.getTime(), moderator, now, false, BanStatus.BANNED,
                getPostReport(request.getPostReportId()), getCommentReport(request.getCommentReportId())
        ));
        checkLogin(usernameOf(user.getId()));
        return toDto(saved);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public BanDto updateById(Long id, BanDto request, String username) {
        var moderator = userService.getActiveUser(username);
        var entity = getEntity(id);
        if (request.getUser() == null || !entity.getUser().getId().equals(request.getUser().getId())) {
            throw new IllegalArgumentException("Banned user cannot be changed");
        }
        if (request.getTime() != null && !request.getTime().isAfter(OffsetDateTime.now())) {
            throw new IllegalArgumentException("Ban expiration must be in the future");
        }
        var saved = repository.save(new BanEntity(
                entity.getId(), entity.getUser(), request.getMessage(), request.getTime(),
                moderator, entity.getBannedAt(), entity.getIsDeleted(),
                request.getStatus() == null ? entity.getStatus() : request.getStatus(),
                getPostReport(request.getPostReportId()), getCommentReport(request.getCommentReportId())
        ));
        checkLogin(usernameOf(entity.getUser().getId()));
        return toDto(saved);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public BanDto deleteById(Long id, String username) {
        userService.getActiveUser(username);
        var entity = getEntity(id);
        entity.setIsDeleted(true);
        entity.setStatus(BanStatus.UNBANNED);
        checkLogin(usernameOf(entity.getUser().getId()));
        return toDto(repository.save(entity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public BanDto finalDeleteById(Long id) {
        var entity = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ban not found"));
        var result = toDto(entity);
        try {
            repository.delete(entity);
            repository.flush();
            checkLogin(usernameOf(entity.getUser().getId()));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Record is still referenced", exception);
        }
        return result;
    }

    private String usernameOf(Long id) {
        return userRepository.findById(id).orElseThrow().getUsername();
    }

    public BanDto checkLogin(String username) {
        var user = userRepository.findByUsernameAndIsDeletedFalse(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        var bans = repository.findAllByUserIdAndIsDeletedFalseOrderByBannedAtDesc(user.getId());
        var now = OffsetDateTime.now();
        BanEntity active = null;
        for (var ban : bans) {
            if (ban.getStatus() == BanStatus.BANNED) {
                if (ban.getTime() != null && !ban.getTime().isAfter(now)) {
                    ban.setStatus(BanStatus.UNBANNED);
                } else if (active == null) {
                    active = ban;
                }
            }
        }
        var roles = new ArrayList<>(user.getRoles());
        if (active != null) {
            roles.removeIf(role -> "ROLE_USER".equals(role.getName()));
        } else if (roles.stream().noneMatch(role -> "ROLE_USER".equals(role.getName()) && !Boolean.TRUE.equals(role.getIsDeleted()))) {
            roles.add(roleRepository.findByNameAndIsDeletedFalse("ROLE_USER")
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "ROLE_USER not found")));
        }
        user.setRoles(roles);
        userRepository.saveAndFlush(user);
        return active == null ? null : toDto(active);
    }

    private PostReportEntity getPostReport(Long id) {
        return id == null ? null : postReportService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post report not found"));
    }

    private CommentReportEntity getCommentReport(Long id) {
        return id == null ? null : commentReportService.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment report not found"));
    }

    private BanEntity getEntity(Long id) {
        return repository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ban not found"));
    }

    private BanDto toDto(BanEntity entity) {
        return new BanDto(entity.getId(), entity.getUser(), entity.getMessage(), entity.getTime(),
                entity.getModerator(), entity.getBannedAt(), entity.getIsDeleted(), entity.getStatus(),
                entity.getPostReport() == null ? null : entity.getPostReport().getId(),
                entity.getCommentReport() == null ? null : entity.getCommentReport().getId());
    }
}
