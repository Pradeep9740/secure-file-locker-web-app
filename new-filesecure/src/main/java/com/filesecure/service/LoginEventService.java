package com.filesecure.service;

import com.filesecure.model.LoginActivity;
import com.filesecure.model.User;
import com.filesecure.repository.LoginActivityRepository;
import com.filesecure.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletRequest;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;

@Service
public class LoginEventService {

    @Autowired
    private LoginActivityRepository loginActivityRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationService notificationService;

    public void handleSuccess(HttpServletRequest request, String username) {
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) return;

        String ip = request.getRemoteAddr();
        String userAgent = request.getHeader("User-Agent");
        String fingerprint = fingerprint(ip, userAgent);

        LoginActivity activity = loginActivityRepository
                .findByUserAndDeviceFingerprint(user, fingerprint)
                .orElse(null);

        if (activity == null) {
            activity = new LoginActivity();
            activity.setUser(user);
            activity.setDeviceFingerprint(fingerprint);
            activity.setUserAgent(userAgent);
            activity.setIpAddress(ip);
            activity.setFirstSeen(LocalDateTime.now());
            activity.setLastSeen(LocalDateTime.now());
            loginActivityRepository.save(activity);
            notificationService.notifyLoginFromNewDevice(user, ip, userAgent);
        } else {
            activity.setLastSeen(LocalDateTime.now());
            loginActivityRepository.save(activity);
        }
    }

    private String fingerprint(String ip, String userAgent) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String canonical = (ip == null ? "" : ip) + "|" + (userAgent == null ? "" : userAgent);
            byte[] hash = digest.digest(canonical.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            return (ip + "|" + userAgent);
        }
    }
}