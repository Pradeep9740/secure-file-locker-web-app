package com.filesecure.service;

import com.filesecure.model.PasswordResetToken;
import com.filesecure.model.User;
import com.filesecure.repository.PasswordResetTokenRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class PasswordResetService {

    @Autowired
    private PasswordResetTokenRepository tokenRepository;

    @Autowired
    private UserService userService;

    public PasswordResetToken createTokenForUser(User user) {
        String token = UUID.randomUUID().toString();
        LocalDateTime expires = LocalDateTime.now().plusHours(1);
        PasswordResetToken prt = new PasswordResetToken(token, user, expires);
        return tokenRepository.save(prt);
    }

    public Optional<PasswordResetToken> validateToken(String token) {
        return tokenRepository.findByToken(token)
                .filter(t -> !t.isUsed())
                .filter(t -> t.getExpiresAt().isAfter(LocalDateTime.now()));
    }

    public boolean resetPassword(String token, String newPassword) {
        Optional<PasswordResetToken> opt = validateToken(token);
        if (opt.isPresent()) {
            PasswordResetToken t = opt.get();
            userService.updatePassword(t.getUser(), newPassword);
            t.setUsed(true);
            tokenRepository.save(t);
            return true;
        }
        return false;
    }
}