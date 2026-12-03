package ru.MyCollection.App.controller;

import lombok.AllArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import ru.MyCollection.App.dto.CreateUploadedFileDto;
import ru.MyCollection.App.repository.UserRepository;
import ru.MyCollection.App.service.LocalFileStorageService;
import ru.MyCollection.App.service.UploadedFileService;

import java.io.IOException;
import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/media")
@AllArgsConstructor
public class UploadedFileController {

    private final LocalFileStorageService fileStorageService;
    private final UploadedFileService uploadedFileService;
    private final UserRepository userRepository;

    @PreAuthorize("isAuthenticated()")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upload(
            @RequestParam("file") MultipartFile file,
            Principal principal
    ) throws IOException {

        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        var uploader = userRepository.findByUsername(principal.getName())
                .filter(user -> !Boolean.TRUE.equals(user.getIsDeleted()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found or deleted"
                ));
        var uploadedFile = uploadedFileService.createUploadedFile(
                new CreateUploadedFileDto(file, uploader.getId())
        );
        var url = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment(uploadedFile.getUri())
                .build()
                .toUriString();

        return ResponseEntity.status(201).body(
                Map.of(
                        "id", uploadedFile.getId(),
                        "filename", uploadedFile.getUri(),
                        "url", url
                )
        );
    }

    @GetMapping("/{filename:.+}")
    public ResponseEntity<Resource> getFile(
            @PathVariable String filename
    ) throws IOException {

        Resource resource = fileStorageService.load(filename);

        String contentType = fileStorageService.getContentType(filename);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + resource.getFilename() + "\""
                )
                .body(resource);
    }
}
