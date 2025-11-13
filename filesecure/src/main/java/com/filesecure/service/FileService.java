package com.filesecure.service;

import com.filesecure.model.FileEntity;
import com.filesecure.model.User;
import com.filesecure.repository.FileRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class FileService {

    @Value("${file.upload-dir:./uploads}")
    private String uploadDir;

    @Autowired
    private FileRepository fileRepository;

    public FileEntity storeFile(MultipartFile file, User user) throws IOException {
        // Create upload directory if it doesn't exist
        Path uploadPath = Paths.get(uploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // Generate unique filename
        String originalFilename = file.getOriginalFilename();
        String fileExtension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        String uniqueFilename = UUID.randomUUID().toString() + fileExtension;

        // Save file to disk
        Path filePath = uploadPath.resolve(uniqueFilename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // Create file entity
        FileEntity fileEntity = new FileEntity();
        fileEntity.setFilename(uniqueFilename);
        fileEntity.setOriginalFilename(originalFilename);
        fileEntity.setFileType(file.getContentType());
        fileEntity.setSize(file.getSize());
        fileEntity.setFilePath(filePath.toString());
        fileEntity.setUser(user);

        return fileRepository.save(fileEntity);
    }

    public List<FileEntity> getUserFiles(User user) {
        return fileRepository.findByUserOrderByUploadedAtDesc(user);
    }

    public Optional<FileEntity> getFile(Long fileId, User user) {
        return fileRepository.findById(fileId)
                .filter(file -> file.getUser().getId().equals(user.getId()));
    }

    public void deleteFile(Long fileId, User user) throws IOException {
        Optional<FileEntity> fileOptional = getFile(fileId, user);
        if (fileOptional.isPresent()) {
            FileEntity file = fileOptional.get();
            // Delete file from disk
            Files.deleteIfExists(Paths.get(file.getFilePath()));
            // Delete from database
            fileRepository.delete(file);
        }
    }

    public Path getFilePath(String filename) {
        return Paths.get(uploadDir).resolve(filename);
    }
}