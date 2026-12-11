package ru.MyCollection.App.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.MyCollection.App.dto.*;
import ru.MyCollection.App.service.ItemService;
import java.security.Principal;

@RestController
@RequiredArgsConstructor
@RequestMapping("/items")
public class ItemController {
    private final ItemService itemService;

    @GetMapping
    public ResponseEntity<List<CatalogResponseDto>> findItems() {
        return ResponseEntity.status(HttpStatus.OK).body(itemService.findPublicItems(null));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<CatalogResponseDto>> findUserItems(@PathVariable Long userId) {
        return ResponseEntity.status(HttpStatus.OK).body(itemService.findPublicItems(userId));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<CatalogResponseDto>> findMyItems(Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(itemService.findMyItems(principal.getName()));
    }


    @GetMapping("/{id}")
    public ResponseEntity<CatalogResponseDto> getItem(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(itemService.getVisibleItemById(id, principal == null ? null : principal.getName()));
    }

    @PostMapping("/{id}/like")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LikeCountDto> addLike(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(itemService.addLike(id, principal.getName()));
    }

    @DeleteMapping("/{id}/like")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LikeCountDto> removeLike(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(itemService.removeLike(id, principal.getName()));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CatalogResponseDto> createItem(
            @Valid @RequestBody ItemRequestDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(itemService.createItem(principal.getName(), request));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CatalogResponseDto> updateItem(
            @PathVariable Long id,
            @Valid @RequestBody ItemRequestDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(itemService.updateItem(id, principal.getName(), request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<MessageDto> deleteItem(
            @PathVariable Long id,
            Principal principal
    ) {
        itemService.deleteItem(id, principal.getName());
        return ResponseEntity.status(HttpStatus.OK).body(new MessageDto("Deleted"));
    }
}

