package com.filesecure.service;

import com.filesecure.model.FileEntity;
import com.filesecure.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    @Autowired(required = false)
    private EmailNotificationService emailNotificationService;

    @Autowired(required = false)
    private SmsNotificationService smsNotificationService;

    @Autowired(required = false)
    private PushNotificationService pushNotificationService;

    @Value("${app.notifications.email.enabled:true}")
    private boolean emailEnabled;

    @Value("${app.notifications.sms.enabled:false}")
    private boolean smsEnabled;

    @Value("${app.notifications.push.enabled:false}")
    private boolean pushEnabled;

    public void notifyFileUploaded(User user, FileEntity file) {
        String subject = "File uploaded successfully";
        String body = String.format(
                "Hi %s,\n\nYour file '%s' (%s, %d bytes) was uploaded successfully at %s.\n\nIf this wasn't you, please review your account activity.",
                user.getUsername(),
                file.getOriginalFilename(),
                file.getFileType(),
                file.getSize(),
                file.getUploadedAt()
        );
        dispatch(user, subject, body);
    }

    public void notifyFilesUploaded(User user, int count) {
        String subject = "Multiple files uploaded";
        String body = String.format(
                "Hi %s,\n\nYou uploaded %d file(s) successfully.\n\nIf this wasn't you, please review your account activity.",
                user.getUsername(),
                count
        );
        dispatch(user, subject, body);
    }

    public void notifyFileDeleted(User user, FileEntity file) {
        String subject = "File deleted";
        String body = String.format(
                "Hi %s,\n\nYour file '%s' (%s, %d bytes) was deleted.\n\nIf this wasn't you, please secure your account.",
                user.getUsername(),
                file.getOriginalFilename(),
                file.getFileType(),
                file.getSize()
        );
        dispatch(user, subject, body);
    }

    public void notifyLoginFromNewDevice(User user, String ip, String userAgent) {
        String subject = "New device login detected";
        String body = String.format("We noticed a login to your account from a new device. IP: %s\nAgent: %s", ip, userAgent);
        dispatch(user, subject, body);
    }

    public void notifyFileDownloaded(User owner, FileEntity file, String ip) {
        String subject = "Your file was downloaded";
        String body = String.format("File '%s' (%s) was downloaded. IP: %s", file.getOriginalFilename(), file.getFileType(), ip);
        dispatch(owner, subject, body);
    }

    public void notifyFileShared(User owner, FileEntity file, String target) {
        String subject = "Your file was shared";
        String body = String.format("File '%s' was shared with %s.", file.getOriginalFilename(), target);
        dispatch(owner, subject, body);
    }

    private void dispatch(User user, String subject, String body) {
        if (emailEnabled && emailNotificationService != null) {
            emailNotificationService.send(user.getEmail(), subject, body);
        } else {
            System.out.println("[Email disabled] " + subject + " -> " + user.getEmail());
            System.out.println(body);
        }
        if (smsEnabled && smsNotificationService != null) {
            smsNotificationService.send(user, body);
        }
        if (pushEnabled && pushNotificationService != null) {
            pushNotificationService.send(user, subject, body);
        }
    }
}