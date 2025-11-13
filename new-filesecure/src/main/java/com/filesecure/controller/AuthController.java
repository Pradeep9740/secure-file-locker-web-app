package com.filesecure.controller;

import com.filesecure.model.User;
import com.filesecure.service.UserService;
import com.filesecure.model.PasswordResetToken;
import com.filesecure.repository.PasswordResetTokenRepository;
import com.filesecure.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.security.crypto.password.PasswordEncoder;

@Controller
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository tokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.reset-token.expiry-minutes:60}")
    private int tokenExpiryMinutes;

    @GetMapping("/register")
    public String showRegistrationForm(Model model) {
        model.addAttribute("user", new User());
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(@ModelAttribute User user, Model model) {
        try {
            userService.registerUser(user);
            return "redirect:/login?registered";
        } catch (RuntimeException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("user", user);
            return "register";
        }
    }

    @GetMapping("/forgot")
    public String showForgotPassword(Model model) {
        return "forgot";
    }

    @PostMapping("/forgot")
    public String handleForgotPassword(@RequestParam("email") String email, Model model) {
        // Always show a success message to avoid account enumeration
        model.addAttribute("message", "If an account exists for that email, a reset link has been sent.");

        userRepository.findByEmail(email).ifPresent(user -> {
            // Invalidate any existing tokens for this user
            tokenRepository.deleteByUser(user);

            // Create new token
            PasswordResetToken token = new PasswordResetToken();
            token.setUser(user);
            token.setToken(java.util.UUID.randomUUID().toString());
            token.setExpiresAt(java.time.LocalDateTime.now().plusMinutes(tokenExpiryMinutes));
            tokenRepository.save(token);

            // Build reset link (relative path is fine for dev)
            String resetLink = "/reset?token=" + token.getToken();
            // In a real app, send email. Here we log/display a hint in dev.
            System.out.println("Password reset link for " + user.getEmail() + ": " + resetLink);
        });

        return "forgot";
    }

    @GetMapping("/reset")
    public String showResetPassword(@RequestParam("token") String token, Model model) {
        var tokenOpt = tokenRepository.findByToken(token);
        if (tokenOpt.isEmpty() || tokenOpt.get().getExpiresAt().isBefore(java.time.LocalDateTime.now())) {
            model.addAttribute("error", "Invalid or expired reset link.");
            model.addAttribute("tokenValid", false);
            return "reset";
        }
        model.addAttribute("tokenValid", true);
        model.addAttribute("token", token);
        return "reset";
    }

    @PostMapping("/reset")
    public String handleResetPassword(@RequestParam("token") String token,
                                      @RequestParam("password") String password,
                                      @RequestParam("confirmPassword") String confirmPassword,
                                      Model model) {
        var tokenOpt = tokenRepository.findByToken(token);
        if (tokenOpt.isEmpty() || tokenOpt.get().getExpiresAt().isBefore(java.time.LocalDateTime.now())) {
            model.addAttribute("error", "Invalid or expired reset link.");
            model.addAttribute("tokenValid", false);
            return "reset";
        }

        if (password == null || password.length() < 6) {
            model.addAttribute("error", "Password must be at least 6 characters.");
            model.addAttribute("tokenValid", true);
            model.addAttribute("token", token);
            return "reset";
        }
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "Passwords do not match.");
            model.addAttribute("tokenValid", true);
            model.addAttribute("token", token);
            return "reset";
        }

        PasswordResetToken prt = tokenOpt.get();
        User user = prt.getUser();
        user.setPassword(passwordEncoder.encode(password));
        userRepository.save(user);
        tokenRepository.delete(prt);

        return "redirect:/login?reset=success";
    }
}