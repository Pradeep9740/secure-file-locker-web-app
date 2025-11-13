package com.filesecure.controller;

import com.filesecure.model.PasswordResetToken;
import com.filesecure.model.User;
import com.filesecure.service.PasswordResetService;
import com.filesecure.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

@Controller
public class PasswordController {

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordResetService passwordResetService;

    @GetMapping("/forgot")
    public String forgotPasswordPage() {
        return "forgot";
    }

    @PostMapping("/forgot")
    public String handleForgot(@RequestParam("email") String email, Model model) {
        Optional<User> userOpt = userService.findByEmail(email);
        if (userOpt.isPresent()) {
            PasswordResetToken token = passwordResetService.createTokenForUser(userOpt.get());
            String link = "/reset?token=" + token.getToken();
            model.addAttribute("message", "We sent a reset link to your email.");
            model.addAttribute("resetLink", link); // Dev convenience
        } else {
            model.addAttribute("error", "If the email exists, a reset link has been sent.");
        }
        return "forgot";
    }

    @GetMapping("/reset")
    public String resetPasswordPage(@RequestParam("token") String token, Model model) {
        if (passwordResetService.validateToken(token).isPresent()) {
            model.addAttribute("token", token);
            return "reset";
        }
        model.addAttribute("error", "Invalid or expired token.");
        return "forgot";
    }

    @PostMapping("/reset")
    public String handleReset(@RequestParam("token") String token,
                              @RequestParam("password") String password,
                              Model model) {
        boolean ok = passwordResetService.resetPassword(token, password);
        if (ok) {
            return "redirect:/login?resetSuccess";
        }
        model.addAttribute("error", "Invalid or expired token.");
        return "reset";
    }
}