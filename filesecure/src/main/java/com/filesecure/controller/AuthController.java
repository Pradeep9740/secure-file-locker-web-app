package com.filesecure.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import com.filesecure.model.User;
import com.filesecure.repository.UserRepository;

@Controller
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/register")
    public String showRegisterForm() {
        return "register";  // shows register.html
    }

    @PostMapping("/register")
    public String registerUser(@RequestParam String username,
                               @RequestParam String password,
                               Model model) {
        // Check if username already exists
        if (userRepository.findByUsername(username) != null) {
            model.addAttribute("error", "Username already exists!");
            return "register";
        }

        // Save new user
        User user = new User();
        user.setUsername(username);
        user.setPassword(password); // TODO: hash password with BCrypt
        userRepository.save(user);

        // Add success message
        model.addAttribute("success", "Registration successful! Please login.");
        return "login"; // Redirect to login page
    }

    @GetMapping("/login")
    public String showLoginForm() {
        return "login";  // shows login.html
    }
}
