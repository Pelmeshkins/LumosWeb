package com.pelmeshkin.webAuth;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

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

}