package com.pelmeshkin.webAuth;

import lombok.Setter;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@Setter
@SpringBootApplication
@EnableScheduling
public class WebAuthApplication {
	private JwtCore jwtCore;

    public static void main(String[] args) {
		SpringApplication.run(WebAuthApplication.class, args);
	}

}
