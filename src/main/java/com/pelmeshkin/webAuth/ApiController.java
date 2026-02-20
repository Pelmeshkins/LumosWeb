package com.pelmeshkin.webAuth;

import org.apache.logging.log4j.LogManager;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final String MOD_URL = "http://host.docker.internal:5050/";

    private final Schedule schedule;

    public ApiController(Schedule schedule) {
        this.schedule = schedule;
    }


    @GetMapping("/test")
    public ResponseEntity<?> test() {
        RestTemplate restTemplate = new RestTemplate();
        try {
            Map<String, Object> data = restTemplate.postForObject(MOD_URL+"api/playerList", "{}", Map.class);
            List<String> playerList = (List<String>) data.get("playerList");

            return ResponseEntity.ok(data);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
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
}

