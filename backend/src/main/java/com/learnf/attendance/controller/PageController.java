package com.learnf.attendance.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {
    @GetMapping("/") public String root() { return "redirect:/trainer"; }
    @GetMapping({"/trainer", "/trainer/**", "/learner", "/learner/**"})
    public String workspace() { return "forward:/index.html"; }
}
