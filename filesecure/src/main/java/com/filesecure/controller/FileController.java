package com.filesecure.controller;

import com.filesecure.model.FileEntity;
import com.filesecure.model.User;
import com.filesecure.service.FileService;
import com.filesecure.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/files")
public class FileController {

    @Autowired
    private FileService fileService;

    @Autowired
    private UserService userService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        Optional<User> userOptional = userService.findByUsername(username);

        if (userOptional.isPresent()) {
            User user = userOptional.get();
            List<FileEntity> files = fileService.getUserFiles(user);
            model.addAttribute("files", files);
            long totalSizeBytes = files.stream().mapToLong(FileEntity::getSize).sum();
            model.addAttribute("totalSizeBytes", totalSizeBytes);
        }

        return "dashboard";
    }

    @PostMapping("/upload")
    public String uploadFile(@RequestParam("file") MultipartFile file, Model model) {
        if (file.isEmpty()) {
            model.addAttribute("error", "Please select a file to upload");
            return "upload";
        }

        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = auth.getName();
            Optional<User> userOptional = userService.findByUsername(username);

            if (userOptional.isPresent()) {
                fileService.storeFile(file, userOptional.get());
                model.addAttribute("success", "File uploaded successfully!");
            } else {
                model.addAttribute("error", "User not found");
            }
        } catch (IOException e) {
            model.addAttribute("error", "Failed to upload file: " + e.getMessage());
        }

        return "upload";
    }

    @GetMapping("/download/{fileId}")
    public ResponseEntity<Resource> downloadFile(@PathVariable Long fileId) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = auth.getName();
            Optional<User> userOptional = userService.findByUsername(username);

            if (userOptional.isPresent()) {
                Optional<FileEntity> fileOptional = fileService.getFile(fileId, userOptional.get());
                if (fileOptional.isPresent()) {
                    FileEntity file = fileOptional.get();
                    Path filePath = fileService.getFilePath(file.getFilename());
                    Resource resource = new UrlResource(filePath.toUri());

                    if (resource.exists() && resource.isReadable()) {
                        return ResponseEntity.ok()
                                .header(HttpHeaders.CONTENT_DISPOSITION, 
                                        "attachment; filename=\"" + file.getOriginalFilename() + "\"")
                                .body(resource);
                    }
                }
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/delete/{fileId}")
    public String deleteFile(@PathVariable Long fileId) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = auth.getName();
            Optional<User> userOptional = userService.findByUsername(username);

            if (userOptional.isPresent()) {
                fileService.deleteFile(fileId, userOptional.get());
            }
        } catch (Exception e) {
            // Log error
        }
        return "redirect:/files/dashboard";
    }
}
