package com.filesecure.controller;

import com.filesecure.model.FileEntity;
import com.filesecure.model.User;
import com.filesecure.service.FileService;
import com.filesecure.service.NotificationService;
import com.filesecure.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/files")
public class FileController {

    private static final Logger logger = LoggerFactory.getLogger(FileController.class);

    @Autowired
    private FileService fileService;

    @Autowired
    private UserService userService;

    @Autowired
    private NotificationService notificationService;

    private Optional<User> getAuthenticatedUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return Optional.empty();
        }
        Object principal = auth.getPrincipal();
        if (principal == null || "anonymousUser".equals(principal)) {
            return Optional.empty();
        }
        String username = auth.getName();
        return userService.findByUsername(username);
    }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(name = "q", required = false) String q,
                            @RequestParam(name = "type", required = false) String type,
                            Model model) {
        Optional<User> userOptional = getAuthenticatedUser();
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            List<FileEntity> files = fileService.searchFiles(user, q, type);
            long totalSizeBytes = files.stream().mapToLong(FileEntity::getSize).sum();
            model.addAttribute("files", files);
            model.addAttribute("q", q);
            model.addAttribute("type", type);
            model.addAttribute("totalSizeReadable", formatSize(totalSizeBytes));
        } else {
            logger.warn("User not found for dashboard access");
        }
        return "dashboard";
    }

    @PostMapping("/upload")
    public String uploadFile(@RequestParam("file") MultipartFile file, RedirectAttributes redirectAttributes) {
        if (file.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Please select a file to upload");
            return "redirect:/files/dashboard";
        }

        try {
            Optional<User> userOptional = getAuthenticatedUser();
            if (userOptional.isPresent()) {
                FileEntity saved = fileService.storeFile(file, userOptional.get());
                notificationService.notifyFileUploaded(userOptional.get(), saved);
                redirectAttributes.addFlashAttribute("success", "File uploaded successfully!");
            } else {
                redirectAttributes.addFlashAttribute("error", "User not found");
            }
        } catch (IOException e) {
            logger.error("Failed to upload file", e);
            redirectAttributes.addFlashAttribute("error", "Failed to upload file: " + e.getMessage());
        }

        return "redirect:/files/dashboard";
    }

    private String formatSize(long size) {
        if (size < 1024) return size + " B";
        int exp = (int) (Math.log(size) / Math.log(1024));
        return String.format("%.1f %sB", size / Math.pow(1024, exp), "KMGTPE".charAt(exp - 1));
    }

    @PostMapping("/upload/multiple")
    public String uploadMultiple(@RequestParam("files") MultipartFile[] files, RedirectAttributes redirectAttributes) {
        if (files == null || files.length == 0) {
            redirectAttributes.addFlashAttribute("error", "Please select one or more files to upload");
            return "redirect:/files/dashboard";
        }

        try {
            Optional<User> userOptional = getAuthenticatedUser();
            if (userOptional.isPresent()) {
                int saved = fileService.storeFiles(files, userOptional.get());
                if (saved > 0) {
                    notificationService.notifyFilesUploaded(userOptional.get(), saved);
                    redirectAttributes.addFlashAttribute("success", "Uploaded " + saved + " file(s) successfully!");
                } else {
                    redirectAttributes.addFlashAttribute("error", "No valid files to upload");
                }
            } else {
                redirectAttributes.addFlashAttribute("error", "User not found");
            }
        } catch (IOException e) {
            logger.error("Failed to upload multiple files", e);
            redirectAttributes.addFlashAttribute("error", "Failed to upload files: " + e.getMessage());
        }

        return "redirect:/files/dashboard";
    }

    @GetMapping("/download/{fileId}")
    public ResponseEntity<Resource> downloadFile(@PathVariable("fileId") Long fileId, HttpServletRequest request) {
        Optional<User> userOptional = getAuthenticatedUser();
        if (userOptional.isEmpty()) {
            return ResponseEntity.status(401).build(); // Unauthorized
        }

        try {
            Optional<FileEntity> fileOptional = fileService.getFile(fileId, userOptional.get());
            if (fileOptional.isPresent()) {
                FileEntity file = fileOptional.get();
                Path filePath = fileService.getFilePath(file.getFilename());
                Resource resource = new UrlResource(filePath.toUri());

                if (resource.exists() && resource.isReadable()) {
                    notificationService.notifyFileDownloaded(file.getUser(), file, request.getRemoteAddr());
                    String contentType;
                    try {
                        contentType = Files.probeContentType(filePath);
                    } catch (IOException ex) {
                        contentType = null;
                    }
                    if (contentType == null || contentType.isBlank()) {
                        contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
                    }
                    return ResponseEntity.ok()
                            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getOriginalFilename() + "\"")
                            .header(HttpHeaders.CONTENT_TYPE, contentType)
                            .body(resource);
                }
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error downloading file with ID: {}", fileId, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/stream/{fileId}")
    public ResponseEntity<Resource> streamFile(@PathVariable("fileId") Long fileId) {
        Optional<User> userOptional = getAuthenticatedUser();
        if (userOptional.isEmpty()) {
            return ResponseEntity.status(401).build(); // Unauthorized
        }

        try {
            Optional<FileEntity> fileOptional = fileService.getFile(fileId, userOptional.get());
            if (fileOptional.isPresent()) {
                FileEntity file = fileOptional.get();
                Path filePath = fileService.getFilePath(file.getFilename());
                Resource resource = new UrlResource(filePath.toUri());

                if (resource.exists() && resource.isReadable()) {
                    String contentType;
                    try {
                        contentType = Files.probeContentType(filePath);
                    } catch (IOException ex) {
                        contentType = null;
                    }
                    if (contentType == null || contentType.isBlank()) {
                        contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
                    }
                    return ResponseEntity.ok()
                            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.getOriginalFilename() + "\"")
                            .header(HttpHeaders.CONTENT_TYPE, contentType)
                            .body(resource);
                }
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            logger.error("Error streaming file with ID: {}", fileId, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/preview/{fileId}")
    public String previewFile(@PathVariable("fileId") Long fileId, Model model, RedirectAttributes redirectAttributes) {
        Optional<User> userOptional = getAuthenticatedUser();
        if (userOptional.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "User not authenticated.");
            return "redirect:/files/dashboard";
        }

        Optional<FileEntity> fileOptional = fileService.getFile(fileId, userOptional.get());
        if (fileOptional.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "File not found or access denied.");
            return "redirect:/files/dashboard";
        }

        model.addAttribute("file", fileOptional.get());
        return "preview";
    }

    @PostMapping("/delete/{fileId}")
    public String deleteFile(@PathVariable("fileId") Long fileId, RedirectAttributes redirectAttributes) {
        Optional<User> userOptional = getAuthenticatedUser();
        if (userOptional.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "User not authenticated.");
            return "redirect:/files/dashboard";
        }

        try {
            Optional<FileEntity> fileOptional = fileService.getFile(fileId, userOptional.get());
            fileService.deleteFile(fileId, userOptional.get());
            fileOptional.ifPresent(f -> notificationService.notifyFileDeleted(userOptional.get(), f));
            redirectAttributes.addFlashAttribute("success", "File deleted successfully!");
        } catch (SecurityException e) {
            logger.warn("Unauthorized attempt to delete file with ID: {}", fileId);
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (IOException e) {
            logger.error("Error deleting file with ID: {}", fileId, e);
            redirectAttributes.addFlashAttribute("error", "Error deleting file: " + e.getMessage());
        }
        return "redirect:/files/dashboard";
    }

    @PostMapping("/share/{fileId}")
    public String shareFile(@PathVariable("fileId") Long fileId, @RequestParam("target") String target, RedirectAttributes redirectAttributes) {
        Optional<User> userOptional = getAuthenticatedUser();
        if (userOptional.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "User not authenticated.");
            return "redirect:/files/dashboard";
        }

        try {
            Optional<FileEntity> fileOptional = fileService.getFile(fileId, userOptional.get());
            if (fileOptional.isPresent()) {
                FileEntity file = fileOptional.get();
                notificationService.notifyFileShared(file.getUser(), file, target);
                redirectAttributes.addFlashAttribute("success", "File shared successfully!");
            } else {
                redirectAttributes.addFlashAttribute("error", "File not found.");
            }
        } catch (Exception e) {
            logger.error("Error sharing file with ID: {}", fileId, e);
            redirectAttributes.addFlashAttribute("error", "An unexpected error occurred while sharing the file.");
        }
        return "redirect:/files/dashboard";
    }
}