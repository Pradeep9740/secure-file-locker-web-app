package com.filesecure.service;

import com.filesecure.model.User;
import org.springframework.stereotype.Service;

@Service
public class SmsNotificationService {

    // TODO: Integrate with SMS provider (e.g., Twilio) using credentials.
    public void send(User user, String message) {
        // In real implementation, send to user's phone number.
        System.out.println("[SMS stub] To user " + user.getUsername() + ": " + message);
    }
}