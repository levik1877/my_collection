package ru.MyCollection.App.controller;

import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.MyCollection.App.dto.*;
import ru.MyCollection.App.service.CollectionService;
import ru.MyCollection.App.service.ItemService;
import java.security.Principal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/collections")
public class CollectionController {
    private final CollectionService collectionService;
    private final ItemService itemService;

    @GetMapping
    public ResponseEntity<List<CatalogResponseDto>> findCollections() {
        return ResponseEntity.status(HttpStatus.OK)
                .body(collectionService.findPublicCollections(null));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<CatalogResponseDto>> findMyCollections(Principal principal) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(collectionService.findMyCollections(principal.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CatalogResponseDto> getCollection(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(collectionService.getVisibleCollectionById(id, principal == null ? null : principal.getName()));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<CatalogResponseDto>> findUserCollections(
            @PathVariable Long userId
    ) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(collectionService.findPublicCollections(userId));
    }

    @GetMapping("/{id}/items")
    public ResponseEntity<List<CatalogResponseDto>> findItems(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(itemService.findCollectionItems(id, principal == null ? null : principal.getName()));
    }


    @PostMapping("/{id}/like")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LikeCountDto> addLike(
            @PathVariable Long id,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(collectionService.addLike(id, principal.getName()));
    }

    @DeleteMapping("/{id}/like")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LikeCountDto> removeLike(
            @PathVariable Long id,
            Principal principal)
    {
        return ResponseEntity.status(HttpStatus.OK)
                .body(collectionService.removeLike(id, principal.getName()));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CatalogResponseDto> createCollection(
            @Valid @RequestBody CollectionRequestDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(collectionService.createCollection(principal.getName(), request));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CatalogResponseDto> updateCollection(
            @PathVariable Long id,
            @Valid @RequestBody CollectionRequestDto request,
            Principal principal
    ) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(collectionService.updateCollection(id, principal.getName(), request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<MessageDto> deleteCollection(
            @PathVariable Long id,
            Principal principal
    ) {
        collectionService.deleteCollection(id, principal.getName());
        return ResponseEntity.status(HttpStatus.OK).body(new MessageDto("Deleted"));
    }
}

