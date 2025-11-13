package com.filesecure.service;

import com.filesecure.model.FileEntity;
import com.filesecure.model.User;
import com.filesecure.repository.FileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger logger = LoggerFactory.getLogger(FileService.class);

    @Value("${file.upload-dir:./uploads}")
    private String uploadDir;

    @Autowired
    private FileRepository fileRepository;

    public FileEntity storeFile(MultipartFile file, User user) throws IOException {
        Path uploadPath = Paths.get(uploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
            logger.info("Created upload directory: {}", uploadPath);
        }

        String originalFilename = file.getOriginalFilename();
        String uniqueFilename = UUID.randomUUID().toString() + getFileExtension(originalFilename);

        Path filePath = uploadPath.resolve(uniqueFilename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
        logger.info("Stored file {} for user {}", uniqueFilename, user.getUsername());

        FileEntity fileEntity = new FileEntity();
        fileEntity.setFilename(uniqueFilename);
        fileEntity.setOriginalFilename(originalFilename);
        fileEntity.setFileType(file.getContentType());
        fileEntity.setSize(file.getSize());
        fileEntity.setFilePath(filePath.toString());
        fileEntity.setUser(user);

        return fileRepository.save(fileEntity);
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf("."));
    }

    public int storeFiles(MultipartFile[] files, User user) throws IOException {
        int savedCount = 0;
        if (files == null || files.length == 0) {
            return savedCount;
        }
        for (MultipartFile f : files) {
            if (f != null && !f.isEmpty()) {
                storeFile(f, user);
                savedCount++;
            }
        }
        logger.info("Stored {} files for user {}", savedCount, user.getUsername());
        return savedCount;
    }

    public List<FileEntity> getUserFiles(User user) {
        return fileRepository.findByUserOrderByUploadedAtDesc(user);
    }

    public List<FileEntity> searchFiles(User user, String query, String type) {
        String q = query == null ? "" : query.trim();
        String t = type == null ? "" : type.trim();

        if (!q.isEmpty() && !t.isEmpty()) {
            return fileRepository
                    .findByUserAndOriginalFilenameContainingIgnoreCaseAndFileTypeContainingIgnoreCaseOrderByUploadedAtDesc(user, q, t);
        } else if (!q.isEmpty()) {
            return fileRepository
                    .findByUserAndOriginalFilenameContainingIgnoreCaseOrderByUploadedAtDesc(user, q);
        } else if (!t.isEmpty()) {
            return fileRepository
                    .findByUserAndFileTypeContainingIgnoreCaseOrderByUploadedAtDesc(user, t);
        }
        return getUserFiles(user);
    }

    public Optional<FileEntity> getFile(Long fileId, User user) {
        return fileRepository.findByIdAndUser(fileId, user);
    }

    public void deleteFile(Long fileId, User user) throws IOException {
        Optional<FileEntity> fileOptional = fileRepository.findByIdAndUser(fileId, user);
        if (fileOptional.isPresent()) {
            FileEntity file = fileOptional.get();
            try {
                Files.deleteIfExists(Paths.get(file.getFilePath()));
                fileRepository.delete(file);
                logger.info("Deleted file {} for user {}", file.getFilename(), user.getUsername());
            } catch (IOException e) {
                logger.error("Error deleting file {} for user {}", file.getFilename(), user.getUsername(), e);
                throw e;
            }
        } else {
            throw new SecurityException("User does not have permission to delete this file.");
        }
    }

    public Path getFilePath(String filename) {
        return Paths.get(uploadDir).resolve(filename);
    }
}