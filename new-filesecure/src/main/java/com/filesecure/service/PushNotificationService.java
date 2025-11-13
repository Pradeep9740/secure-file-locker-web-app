package com.filesecure.service;

import com.filesecure.model.User;
import org.springframework.stereotype.Service;

@Service
public class PushNotificationService {

    // TODO: Integrate Web Push (e.g., VAPID keys + service worker) or FCM.
    public void send(User user, String title, String body) {
        System.out.println("[Push stub] To user " + user.getUsername() + ": " + title + " - " + body);
    }
}