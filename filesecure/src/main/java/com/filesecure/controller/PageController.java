package com.filesecure.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    @GetMapping("/")
    public String home() {
        return "home";
    }

    @GetMapping("/home")
    public String homePage() {
        return "home";
    }

    @GetMapping("/about")
    public String about() {
        return "about";
    }

    @GetMapping("/contact")
    public String contact() {
        return "contact";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    // ❌ Removed duplicate /register mapping to avoid conflict with AuthController

    @GetMapping("/upload")
    public String upload() {
        return "upload";
    }

    @GetMapping("/admin")
    public String admin() {
        return "admin";
    }
}