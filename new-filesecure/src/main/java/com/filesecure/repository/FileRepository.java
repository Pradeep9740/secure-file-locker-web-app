package com.filesecure.repository;

import com.filesecure.model.FileEntity;
import com.filesecure.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileRepository extends JpaRepository<FileEntity, Long> {
    List<FileEntity> findByUserOrderByUploadedAtDesc(User user);
    Optional<FileEntity> findByIdAndUser(Long id, User user);
    void deleteByIdAndUser(Long id, User user);

    // Search helpers
    List<FileEntity> findByUserAndOriginalFilenameContainingIgnoreCaseOrderByUploadedAtDesc(User user, String name);
    List<FileEntity> findByUserAndFileTypeContainingIgnoreCaseOrderByUploadedAtDesc(User user, String fileType);
    List<FileEntity> findByUserAndOriginalFilenameContainingIgnoreCaseAndFileTypeContainingIgnoreCaseOrderByUploadedAtDesc(User user, String name, String fileType);
}
