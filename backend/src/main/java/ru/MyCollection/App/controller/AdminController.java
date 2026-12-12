package ru.MyCollection.App.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.MyCollection.App.dto.*;
import ru.MyCollection.App.service.AdminTableService;
import java.security.Principal;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AdminTableService service;

    @GetMapping("/users")
    public ResponseEntity<PageDto<AdminRowDto>> users(@RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.status(HttpStatus.OK).body(service.findAll("user", search, page, size));
    }

    @PutMapping("/users/{id}/moderator")
    public ResponseEntity<AdminRowDto> addModerator(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(service.moderator(id, true));
    }

    @DeleteMapping("/users/{id}/moderator")
    public ResponseEntity<AdminRowDto> removeModerator(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(service.moderator(id, false));
    }

    @GetMapping("/tables/{table}")
    public ResponseEntity<PageDto<AdminRowDto>> list(@PathVariable String table, @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.status(HttpStatus.OK).body(service.findAll(table, search, page, size));
    }

    @GetMapping("/tables/{table}/options")
    public ResponseEntity<PageDto<AdminOptionDto>> options(@PathVariable String table, @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.status(HttpStatus.OK).body(service.options(table, search, page, size));
    }

    @PostMapping("/tables/{table}")
    public ResponseEntity<AdminRowDto> create(@PathVariable String table, @RequestBody Map<String, Object> request, Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(table, request, principal.getName()));
    }

    @PutMapping("/tables/{table}/{key}")
    public ResponseEntity<AdminRowDto> update(@PathVariable String table, @PathVariable String key,
            @RequestBody Map<String, Object> request, Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(service.update(table, key, request, principal.getName()));
    }

    @DeleteMapping("/tables/{table}/{key}")
    public ResponseEntity<AdminRowDto> delete(@PathVariable String table, @PathVariable String key) {
        return ResponseEntity.status(HttpStatus.OK).body(service.delete(table, key, false));
    }

    @DeleteMapping("/tables/{table}/{key}/permanent")
    public ResponseEntity<AdminRowDto> permanent(@PathVariable String table, @PathVariable String key) {
        return ResponseEntity.status(HttpStatus.OK).body(service.delete(table, key, true));
    }
}
