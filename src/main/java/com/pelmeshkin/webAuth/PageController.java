package com.pelmeshkin.webAuth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

@Controller
public class PageController {

    @Autowired
    private UserRepository userRepository;

    @GetMapping("/rules")
    public String getRulesPage() {
        return "rules";
    }

    @GetMapping("/shop")
    public String getRulesShop() {
        return "shop";
    }

    @GetMapping("/signup")
    public String getSignupPage() {
        return "signup";
    }

    @GetMapping("/signin")
    public String getSigninPage() {
        return "signin";
    }

    @GetMapping("/cabinet")
    public String getCabinetPage(@AuthenticationPrincipal UserDetailsImpl userDetails, Model model) {
        if (userDetails == null) {
            return "redirect:/signin";
        }

        model.addAttribute("email", userDetails.getEmail());
        model.addAttribute("name", userDetails.getUsername());
        return "cabinet";
    }

    @GetMapping("/test")
    public String getTestPage() {
        return "test";
    }


}