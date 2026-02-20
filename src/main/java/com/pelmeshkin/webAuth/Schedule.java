package com.pelmeshkin.webAuth;

import lombok.Getter;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class Schedule {

    private final RestTemplate restTemplate = new RestTemplate();

    @Getter
    private Map<String, Object> cachedData = new HashMap<>();

    @Scheduled(fixedRate = 20000)
    public void updatePlayerList() {
        try {
            String MOD_URL = "http://host.docker.internal:5050/api/playerList";
            Map data = restTemplate.postForObject(MOD_URL, "{}", Map.class);
            if (data != null) {
                this.cachedData = data;
            }
        } catch (Exception e) {
            System.err.println("Не удалось обновить данные: " + e.getMessage());
        }
    }

}
