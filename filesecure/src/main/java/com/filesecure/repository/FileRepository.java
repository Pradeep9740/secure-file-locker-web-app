package com.filesecure.repository;

import com.filesecure.model.FileEntity;
import com.filesecure.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileRepository extends JpaRepository<FileEntity, Long> {
    List<FileEntity> findByUser(User user);
    List<FileEntity> findByUserOrderByUploadedAtDesc(User user);
    Optional<FileEntity> findByFilenameAndUser(String filename, User user);
    boolean existsByFilenameAndUser(String filename, User user);
}
