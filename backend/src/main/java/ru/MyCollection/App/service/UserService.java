package ru.MyCollection.App.service;

import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.MyCollection.App.dto.UserDto;
import ru.MyCollection.App.dto.UserWithPasswordDto;
import ru.MyCollection.App.model.UserEntity;
import ru.MyCollection.App.repository.UserRepository;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
@AllArgsConstructor
public class UserService {
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public Optional<UserEntity> findById(Long id) {
        return repository.findByIdAndIsDeletedFalse(id);
    }

    @Transactional(readOnly = true)
    public Optional<UserEntity> findByUsername(String username) {
        return repository.findByUsernameAndIsDeletedFalse(username);
    }

    @Transactional(readOnly = true)
    public List<UserDto> findAllUsers() {
        return repository.findAllByIsDeletedFalse().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public UserDto getUserById(Long id) {
        return toDto(getUser(id));
    }

    // getPasswordById
    // setPasswordById нужно придумать как шифровать пароли перед отправкой на клиента

    @Transactional
    public UserDto createUser(UserWithPasswordDto userToCreate) {
        if (repository.findByUsername(userToCreate.getUsername()).isPresent()) {
            throw new IllegalArgumentException("username = " + userToCreate.getUsername()+ " is already used");
        }
        if (repository.findByEmail(userToCreate.getEmail()).isPresent()) {
            throw new IllegalArgumentException("email = " + userToCreate.getEmail() + " is already used");
        }

        var entityToSave = new UserEntity(
                null,
                userToCreate.getRoles(), // вот эту хуйню надо проверять
                userToCreate.getUsername(),
                passwordEncoder.encode(userToCreate.getPassword()),
                userToCreate.getEmail(),
                null,
                LocalDate.now(),
                null,
                LocalDate.now(),
                false
        );

        return toDto(repository.save(entityToSave));
    }

    @Transactional
    public UserDto updateUserById(
            Long id,
            UserDto userToUpdate
    ) {
        var userEntity = getUser(id);

        if (!userToUpdate.getUsername().equals(userEntity.getUsername()) &&
                repository.findByUsername(userToUpdate.getUsername()).isPresent()) {
            throw new IllegalArgumentException(
                    "Username already used: " + userToUpdate.getUsername()
            );
        }

        if (!userToUpdate.getEmail().equals(userEntity.getEmail()) &&
                repository.findByEmail(userToUpdate.getEmail()).isPresent()) {
            throw new IllegalArgumentException(
                    "Email already used: " + userToUpdate.getEmail()
            );
        }

        var userToSave = new UserEntity(
                userEntity.getId(),
                userToUpdate.getRoles(), // И эту
                userToUpdate.getUsername(),
                userEntity.getPasswordHash(),
                userToUpdate.getEmail(),
                userToUpdate.getEmailVerifiedAt(),
                userToUpdate.getCreatedAt(),
                userToUpdate.getUpdateAt(),
                userToUpdate.getLastLoginAt(),
                userToUpdate.getIsDeleted()
        );

        return toDto(repository.save(userToSave));
    }

    @Transactional
    public UserDto deleteUserById(Long id) {
        var userEntity = getUser(id);
        userEntity.setIsDeleted(true);
        return toDto(repository.save(userEntity));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UserDto finalDeleteUserById(Long id) {
        var userEntity = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        repository.delete(repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
        return toDto(userEntity);
    }

    private UserEntity getUser(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id can't be null");
        }
        return repository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Not found user by id = " + id
                ));
    }

    public UserDto toDto(
            UserEntity userEntity
    ) {
        return new UserDto(
                userEntity.getId(),
                userEntity.getRoles(),
                userEntity.getUsername(),
                userEntity.getPasswordHash(),
                userEntity.getEmail(),
                userEntity.getEmailVerifiedAt(),
                userEntity.getCreatedAt(),
                userEntity.getUpdateAt(),
                userEntity.getLastLoginAt(),
                userEntity.getIsDeleted()
        );
    }
    @Transactional(readOnly = true)
    public UserEntity getActiveUser(String username) {
        if (username == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return repository.findByUsernameAndIsDeletedFalse(username)
                .filter(value -> !Boolean.TRUE.equals(value.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
