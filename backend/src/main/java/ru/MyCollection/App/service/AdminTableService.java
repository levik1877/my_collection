package ru.MyCollection.App.service;

import jakarta.persistence.*;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.*;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.RequestStatus;
import ru.MyCollection.App.repository.RoleRepository;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
@PreAuthorize("hasRole('ADMIN')")
public class AdminTableService {
    private final EntityManager entityManager;
    private final AdminTableRegistry registry;
    private final AdminEntityMapper mapper;
    private final AdminMutationService mutations;
    private final PasswordEncoder passwordEncoder;
    private final Validator validator;
    private final UserService userService;
    private final RoleRepository roleRepository;

    @Transactional(readOnly = true)
    public PageDto<AdminRowDto> findAll(String name, String search, int page, int size) {
        var table = registry.get(name);
        var entities = query(table, search, page, size);
        return new PageDto<>(entities.stream().limit(size).map(e -> mapper.toDto(table, e)).toList(), page, size, entities.size() > size);
    }

    @Transactional(readOnly = true)
    public PageDto<AdminOptionDto> options(String name, String search, int page, int size) {
        var entities = query(registry.get(name), search, page, size);
        return new PageDto<>(entities.stream().limit(size)
                .map(e -> new AdminOptionDto(mapper.key(e), mapper.label(e) + (mapper.deleted(e) ? " [deleted]" : ""))).toList(),
                page, size, entities.size() > size);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private List<Object> query(AdminTableRegistry.Table table, String search, int page, int size) {
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Invalid pagination");
        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createQuery((Class) table.entity());
        var root = query.from(table.entity());
        query.select(root);
        if (search != null && !search.isBlank()) {
            String text = search.trim().toLowerCase(Locale.ROOT);
            String pattern = "%" + text.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
            var conditions = new ArrayList<Predicate>();
            for (String name : table.fields()) {
                if (mapper.field(table.entity(), name).getType() == String.class)
                    conditions.add(cb.like(cb.lower(root.get(name)), pattern, '!'));
            }
            if (table.entity() == UserEntity.class) {
                var profiles = query.subquery(Long.class);
                var profile = profiles.from(ProfileEntity.class);
                profiles.select(profile.get("id")).where(cb.equal(profile.get("owner").get("id"), root.get("id")),
                        cb.like(cb.lower(profile.get("publicName")), pattern, '!'));
                conditions.add(cb.exists(profiles));
            }
            if (table.entity() == LocationEntity.class) {
                conditions.add(cb.like(cb.lower(root.get("country").get("name")), pattern, '!'));
                conditions.add(cb.like(cb.lower(root.get("city").get("name")), pattern, '!'));
            }
            if (text.matches("[0-9]+") && table.fields().contains("id")) {
                try { conditions.add(cb.equal(root.get("id"), Long.parseLong(text))); }
                catch (NumberFormatException ignored) { }
            }
            if (!table.fields().contains("id") && text.matches("[0-9]+:[0-9]+")) {
                var parts = text.split(":");
                try { conditions.add(cb.and(cb.equal(root.get("target").get("id"), Long.parseLong(parts[0])),
                        cb.equal(root.get("user").get("id"), Long.parseLong(parts[1])))); }
                catch (NumberFormatException ignored) { }
            }
            query.where(cb.or(conditions.toArray(Predicate[]::new)));
        }
        query.orderBy(table.fields().contains("id") ? List.of(cb.asc(root.get("id"))) :
                List.of(cb.asc(root.get("target").get("id")), cb.asc(root.get("user").get("id"))));
        return entityManager.createQuery(query).setFirstResult(page * size).setMaxResults(size + 1).getResultList();
    }

    public AdminRowDto create(String name, Map<String, Object> request, String username) {
        var table = registry.get(name);
        Object entity;
        try { entity = table.entity().getDeclaredConstructor().newInstance(); }
        catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        apply(table, entity, request, true, username);
        mutations.lockBeforeCreate(entity);
        mutations.validate(entity, true);
        if (entity instanceof PostVoteEntity vote && entityManager.find(PostVoteEntity.class, new PostVoteEntity.Key(vote.getTarget().getId(), vote.getUser().getId())) != null ||
                entity instanceof CommentVoteEntity commentVote && entityManager.find(CommentVoteEntity.class, new CommentVoteEntity.Key(commentVote.getTarget().getId(), commentVote.getUser().getId())) != null)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vote already exists, including deleted votes");
        entityManager.persist(entity);
        entityManager.flush();
        mutations.afterChange(entity, null, false);
        return mapper.toDto(table, entity);
    }

    public AdminRowDto update(String name, String key, Map<String, Object> request, String username) {
        var table = registry.get(name);
        var entity = find(table, key);
        mutations.lock(entity);
        var previous = mutations.snapshot(entity);
        apply(table, entity, request, false, username);
        mutations.validate(entity, false);
        entityManager.flush();
        mutations.afterChange(entity, previous, false);
        return mapper.toDto(table, entity);
    }

    public AdminRowDto delete(String name, String key, boolean permanent) {
        var table = registry.get(name);
        var entity = find(table, key);
        mutations.lock(entity);
        var previous = mutations.snapshot(entity);
        var result = mapper.toDto(table, entity);
        if (permanent) entityManager.remove(entity);
        else mapper.write(entity, "isDeleted", true);
        entityManager.flush();
        mutations.afterChange(entity, previous, permanent);
        return permanent ? result : mapper.toDto(table, entity);
    }

    public AdminRowDto moderator(Long id, boolean enabled) {
        var user = entityManager.find(UserEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (user == null || Boolean.TRUE.equals(user.getIsDeleted())) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        var roles = new ArrayList<>(user.getRoles());
        roles.removeIf(role -> "ROLE_MODERATOR".equals(role.getName()));
        if (enabled) roles.add(roleRepository.findByNameAndIsDeletedFalse("ROLE_MODERATOR")
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "ROLE_MODERATOR not found")));
        user.setRoles(roles);
        entityManager.flush();
        return mapper.toDto(registry.get("user"), user);
    }

    private Object find(AdminTableRegistry.Table table, String key) {
        Object id;
        try {
            if (table.entity() == PostVoteEntity.class || table.entity() == CommentVoteEntity.class) {
                var parts = key.split(":", -1);
                if (parts.length != 2) throw new IllegalArgumentException();
                long target = Long.parseLong(parts[0]), user = Long.parseLong(parts[1]);
                if (target <= 0 || user <= 0) throw new IllegalArgumentException();
                id = table.entity() == PostVoteEntity.class ? new PostVoteEntity.Key(target, user) : new CommentVoteEntity.Key(target, user);
            } else {
                id = Long.parseLong(key);
                if ((Long) id <= 0) throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid record key"); }
        var entity = entityManager.find(table.entity(), id);
        if (entity == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found");
        return entity;
    }

    private void apply(AdminTableRegistry.Table table, Object entity, Map<String, Object> request, boolean create, String username) {
        for (var entry : request.entrySet()) {
            String name = entry.getKey();
            if (table.entity() == UserEntity.class && name.equals("password")) continue;
            if (!table.fields().contains(name)) throw new IllegalArgumentException("Unknown field: " + name);
            if (table.readOnly().contains(name)) continue;
            var field = mapper.field(table.entity(), name);
            Object value = mapper.convert(field, entry.getValue());
            if (!create && field.isAnnotationPresent(Id.class)) {
                if (value == null || !mapper.id(mapper.read(entity, name)).equals(mapper.id(value)))
                    throw new IllegalArgumentException("Composite key cannot be changed");
                continue;
            }
            mapper.write(entity, name, value);
        }
        for (String name : table.fields()) {
            var field = mapper.field(table.entity(), name);
            if (create && Collection.class.isAssignableFrom(field.getType()) && mapper.read(entity, name) == null)
                mapper.write(entity, name, new ArrayList<>());
            if (create && Set.of("createdAt", "createAt", "bannedAt", "subscribeAt").contains(name) && mapper.read(entity, name) == null)
                mapper.write(entity, name, field.getType() == LocalDate.class ? LocalDate.now() : OffsetDateTime.now());
            if (!create && Set.of("updatedAt", "updateAt").contains(name))
                mapper.write(entity, name, field.getType() == LocalDate.class ? LocalDate.now() : OffsetDateTime.now());
            if (create && name.equals("author") && table.readOnly().contains(name))
                mapper.write(entity, name, userService.getActiveUser(username));
            var value = mapper.read(entity, name);
            var column = field.getAnnotation(Column.class);
            var join = field.getAnnotation(JoinColumn.class);
            if (!field.isAnnotationPresent(Id.class) && value == null && (table.required().contains(name) ||
                    column != null && !column.nullable() || join != null && !join.nullable()))
                throw new IllegalArgumentException(name + ": " + "The field is required");
            if (value instanceof String text && table.required().contains(name) && text.isBlank())
                throw new IllegalArgumentException(name + ": The field must not be blank");
            if (value instanceof String text && column != null && !column.columnDefinition().equalsIgnoreCase("text") && text.length() > column.length())
                throw new IllegalArgumentException(name + ": maximum length is " + column.length());
            if (value instanceof BigDecimal decimal && column != null && column.precision() > 0 &&
                    (decimal.scale() > column.scale() || decimal.precision() - decimal.scale() > column.precision() - column.scale()))
                throw new IllegalArgumentException(name + ": invalid decimal precision");
        }
        if (table.name().startsWith("request_")) {
            var status = mapper.read(entity, "status");
            if (status == RequestStatus.PENDING) {
                mapper.write(entity, "checkerModerator", null);
                mapper.write(entity, "checkedAt", null);
                mapper.write(entity, "checkedMessage", null);
            } else {
                if (mapper.read(entity, "checkerModerator") == null) mapper.write(entity, "checkerModerator", userService.getActiveUser(username));
                if (mapper.read(entity, "checkedAt") == null) mapper.write(entity, "checkedAt", OffsetDateTime.now());
            }
        }
        if (entity instanceof UserEntity user) {
            Object rawPassword = request.get("password");
            String password = rawPassword instanceof String text ? text : null;
            if (rawPassword != null && password == null) throw new IllegalArgumentException("Password must be a string");
            var dto = new UserWithPasswordDto(null, user.getRoles(), user.getUsername(),
                    create || rawPassword != null ? password : "unchanged-password", user.getEmail(), null, null, null, null, false);
            var violations = validator.validate(dto);
            if (!violations.isEmpty()) throw new IllegalArgumentException(violations.iterator().next().getMessage());
            if (create || rawPassword != null) {
                if (password.getBytes(StandardCharsets.UTF_8).length > 72) throw new IllegalArgumentException("Password exceeds 72 bytes");
                user.setPasswordHash(passwordEncoder.encode(password));
            }
        }
    }
}
