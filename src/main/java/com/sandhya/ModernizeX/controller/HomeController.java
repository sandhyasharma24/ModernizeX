package com.sandhya.ModernizeX.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the static single-page login/dashboard UI at the root path.
 * The actual HTML is in src/main/resources/static/index.html which
 * Spring Boot automatically serves as a static resource; this controller
 * simply forwards any "/" request to it.
 */
@Controller
public class HomeController {

    @GetMapping("/")
    public String home() {
        return "forward:/index.html";
    }
}
