package ru.MyCollection.App.service;


import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ru.MyCollection.App.repository.LocalFileStorageRepository;

import java.io.IOException;


@Service
@Transactional
@AllArgsConstructor
public class LocalFileStorageService {
    private final LocalFileStorageRepository localFileStorageRepository;

    public String save(MultipartFile file) throws IOException {
        return localFileStorageRepository.save(file);
    }

    public Resource load(String filename) throws IOException {
        return localFileStorageRepository.load(filename);
    }

    public String getContentType(String filename) throws IOException {
        return localFileStorageRepository.getContentType(filename);
    }

}
