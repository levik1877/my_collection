package ru.MyCollection.App.controller;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.MyCollection.App.dto.*;
import ru.MyCollection.App.service.TagSuggestionService;
import java.security.Principal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/tags/suggest")
@PreAuthorize("isAuthenticated()")
public class TagSuggestionController {
    private final TagSuggestionService service;
    @PostMapping
    public ResponseEntity<List<TagDto>> suggest(@Valid @RequestBody TagSuggestionDto request, Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(service.suggest(request, principal.getName()));
    }
}
