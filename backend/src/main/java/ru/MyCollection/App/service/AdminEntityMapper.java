package ru.MyCollection.App.service;

import jakarta.persistence.*;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.*;
import ru.MyCollection.App.model.*;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Component
@RequiredArgsConstructor
public class AdminEntityMapper {
    private final EntityManager entityManager;

    public Field field(Class<?> type, String name) {
        try {
            var field = type.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Unknown field: " + name);
        }
    }

    public Object read(Object entity, String name) {
        try { return field(Hibernate.getClass(entity), name).get(Hibernate.unproxy(entity)); }
        catch (IllegalAccessException e) { throw new IllegalStateException(e); }
    }

    public void write(Object entity, String name, Object value) {
        try { field(Hibernate.getClass(entity), name).set(Hibernate.unproxy(entity), value); }
        catch (IllegalAccessException e) { throw new IllegalStateException(e); }
    }

    public Long id(Object entity) {
        return (Long) entityManager.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(entity);
    }

    public boolean deleted(Object entity) { return Boolean.TRUE.equals(read(entity, "isDeleted")); }

    public Object key(Object entity) {
        if (entity instanceof PostVoteEntity || entity instanceof CommentVoteEntity)
            return id(read(entity, "target")) + ":" + id(read(entity, "user"));
        return id(entity);
    }

    public String label(Object entity) {
        if (entity instanceof LocationEntity location)
            return location.getCountry().getName() + ", " + location.getCity().getName();
        for (String name : List.of("publicName", "username", "name", "title", "extension", "message", "body")) {
            try {
                var value = read(entity, name);
                if (value instanceof String text && !text.isBlank()) return text.length() > 120 ? text.substring(0, 120) : text;
            } catch (IllegalArgumentException ignored) { }
        }
        return "#" + key(entity);
    }

    public AdminReferenceDto reference(Object entity) {
        return new AdminReferenceDto(id(entity), label(entity), entity instanceof RoleEntity role ? role.getName() : null);
    }

    public AdminRowDto toDto(AdminTableRegistry.Table table, Object entity) {
        var values = new LinkedHashMap<String, Object>();
        for (String name : table.fields()) {
            var value = read(entity, name);
            if (value instanceof Collection<?> list) values.put(name, list.stream().map(this::reference).toList());
            else if (value != null && isRelation(field(table.entity(), name))) values.put(name, reference(value));
            else values.put(name, value);
        }
        return new AdminRowDto(values);
    }

    public boolean isRelation(Field field) {
        return field.isAnnotationPresent(ManyToOne.class) || field.isAnnotationPresent(OneToOne.class);
    }

    public Object convert(Field field, Object raw) {
        if (raw == null) return null;
        if (isRelation(field)) return relation(field.getType(), raw);
        if (Collection.class.isAssignableFrom(field.getType())) {
            if (!(raw instanceof List<?> values)) throw new IllegalArgumentException(field.getName() + " must be an array");
            var type = (Class<?>) ((ParameterizedType) field.getGenericType()).getActualTypeArguments()[0];
            var result = new ArrayList<Object>();
            var ids = new HashSet<Long>();
            for (var value : values) {
                var linked = relation(type, value);
                if (ids.add(id(linked))) result.add(linked);
            }
            return result;
        }
        return scalar(field.getType(), raw);
    }

    private Object relation(Class<?> type, Object raw) {
        if (!(raw instanceof Map<?, ?> value) || value.get("id") == null) throw new IllegalArgumentException("Relation must contain id");
        Long id = (Long) scalar(Long.class, value.get("id"));
        var entity = entityManager.find(type, id);
        if (entity == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Related record not found");
        return entity;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public Object scalar(Class<?> type, Object raw) {
        try {
            if (type == String.class) {
                if (!(raw instanceof String)) throw new IllegalArgumentException();
                return raw;
            }
            if (type == Boolean.class) {
                if (!(raw instanceof Boolean)) throw new IllegalArgumentException();
                return raw;
            }
            String value = raw.toString();
            if (type == Long.class) return new BigDecimal(value).longValueExact();
            if (type == Integer.class) return new BigDecimal(value).intValueExact();
            if (type == BigDecimal.class) return new BigDecimal(value);
            if (type == LocalDate.class) return LocalDate.parse(value);
            if (type == OffsetDateTime.class) return OffsetDateTime.parse(value);
            if (type.isEnum()) return Enum.valueOf((Class<? extends Enum>) type, value);
        } catch (RuntimeException e) { throw new IllegalArgumentException("Invalid value for " + type.getSimpleName()); }
        throw new IllegalArgumentException("Unsupported field type");
    }
}
