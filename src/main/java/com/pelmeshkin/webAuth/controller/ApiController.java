package com.pelmeshkin.webAuth.controller;

import com.pelmeshkin.webAuth.Schedule;
import com.pelmeshkin.webAuth.User;
import com.pelmeshkin.webAuth.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final String MOD_URL = "http://host.docker.internal:5050/";

    private final Schedule schedule;

    @Autowired
    private UserRepository userRepository;

    public ApiController(Schedule schedule) {
        this.schedule = schedule;
    }


    @GetMapping("/checkOnline")
    public ResponseEntity<?> checkOnline() {
        Map<String, Object> data = schedule.getCachedData();

        if (data == null || data.isEmpty()) {return ResponseEntity.ok(0);}
        int online =  ((List<?>) data.get("playerList")).size();
        return ResponseEntity.ok(online);
    }


    @GetMapping("/check/{name}")
    public ResponseEntity<?> isPlayerOnline(@PathVariable String name) {
        Map<String, Object> data = schedule.getCachedData();

        if (data == null || data.isEmpty()) {return ResponseEntity.ok(0);}
        List<String> playerList = (List<String>) data.get("playerList");
        return ResponseEntity.ok(playerList.contains(name));
    }


    @PostMapping("/forum/sync-user")
    public ResponseEntity<?> syncUser(Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        User user = userRepository.findDistinctByUsername(principal.getName()).orElseThrow();

        Map<String, Object> userData = new HashMap<>();
        userData.put("username", user.getUsername());
        userData.put("email", user.getEmail());

        return ResponseEntity.ok(userData);
    }
}

