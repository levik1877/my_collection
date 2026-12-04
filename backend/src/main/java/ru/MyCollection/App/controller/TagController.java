package ru.MyCollection.App.controller;

import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.MyCollection.App.dto.TagDto;
import ru.MyCollection.App.service.TagService;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/tags")
public class TagController {
    private final TagService tagService;

    @GetMapping
    public ResponseEntity<List<TagDto>> findTags(@RequestParam(defaultValue = "") String name) {
        return ResponseEntity.status(HttpStatus.OK).body(tagService.searchTags(name));
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<TagDto> createTag(@Valid @RequestBody TagDto tagToCreate) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tagService.createTag(tagToCreate));
    }
}
