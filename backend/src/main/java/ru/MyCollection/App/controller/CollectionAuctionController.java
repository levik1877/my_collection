package ru.MyCollection.App.controller;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import ru.MyCollection.App.service.CollectionAuctionService;
import ru.MyCollection.App.dto.*;
import java.security.Principal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/auctions/collections")
public class CollectionAuctionController {
    private final CollectionAuctionService service;

    @GetMapping
    public ResponseEntity<List<CollectionAuctionDto>> findAll(Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(service.findAll(principal == null ? null : principal.getName()));
    }
    @GetMapping("/{id}")
    public ResponseEntity<CollectionAuctionDto> getById(@PathVariable Long id, Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getById(id, principal == null ? null : principal.getName()));
    }
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CollectionAuctionDto> create(@Valid @RequestBody CollectionAuctionDto request, Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, principal.getName()));
    }
    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CollectionAuctionDto> update(@PathVariable Long id,
    @Valid @RequestBody CollectionAuctionDto request, Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(service.updateById(id, request, principal.getName()));
    }
    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CollectionAuctionDto> delete(@PathVariable Long id, Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(service.deleteById(id, principal.getName()));
    }
    @PutMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public ResponseEntity<CollectionAuctionDto> review(@PathVariable Long id,
    @Valid @RequestBody AuctionReviewDto request) {
        return ResponseEntity.status(HttpStatus.OK).body(service.review(id, request));
    }
    @PostMapping("/{id}/bids")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CollectionAuctionBidDto> bid(@PathVariable Long id,
    @Valid @RequestBody CreateAuctionBidDto request, Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.placeBid(id, request, principal.getName()));
    }
}
