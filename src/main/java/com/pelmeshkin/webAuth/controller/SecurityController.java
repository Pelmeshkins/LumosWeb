package com.pelmeshkin.webAuth.controller;

import com.pelmeshkin.webAuth.*;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class SecurityController {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private AuthenticationManager authenticationManager;
    private JwtCore jwtCore;

    private final RestTemplate restTemplate;

    @Value("${flarum.api.url}")
    private String flarumApiUrl;

    @Value("${flarum.api.key}")
    private String flarumApiKey;

    @Autowired
    public void setUserRepository(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Autowired
    public void setPasswordEncoder(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Autowired
    public void setAuthenticationManager(AuthenticationManager authenticationManager) {
        this.authenticationManager = authenticationManager;
    }

    @Autowired
    public void setJwtCore(JwtCore jwtCore) {
        this.jwtCore = jwtCore;
    }

    public SecurityController() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        this.restTemplate = new RestTemplate(factory);
    }

    private void syncWithFlarum(String username, String email, String password, HttpServletResponse response) {
        String identification = username;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> tokenPayload = Map.of(
                "identification", identification,
                "password", password,
                "remember", 1
        );

        HttpEntity<Map<String, Object>> tokenEntity = new HttpEntity<>(tokenPayload, headers);

        String rememberToken = null;

        try {
            System.out.println("[Flarum] Attempting token request for " + identification);
            ResponseEntity<Map> tokenResp = restTemplate.postForEntity(
                    flarumApiUrl + "/token", tokenEntity, Map.class);
            System.out.println("[Flarum] Token request status: " + tokenResp.getStatusCode());
            if (tokenResp.getStatusCode().is2xxSuccessful()) {
                rememberToken = (String) tokenResp.getBody().get("token");
                System.out.println("[Flarum] Token received successfully");
            }
        } catch (Exception e) {
            System.err.println("[Flarum] Token request failed: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }

        if (rememberToken == null) {
            Map<String, Object> attributes = Map.of(
                    "username", username,
                    "email", email != null ? email : username + "@lumos.local",
                    "password", password,
                    "is_email_confirmed", true
            );

            Map<String, Object> userPayload = Map.of(
                    "data", Map.of("type", "users", "attributes", attributes)
            );

            HttpHeaders adminHeaders = new HttpHeaders();
            adminHeaders.setContentType(MediaType.APPLICATION_JSON);
            adminHeaders.set("Authorization", "Token " + flarumApiKey);

            HttpEntity<Map<String, Object>> createEntity = new HttpEntity<>(userPayload, adminHeaders);

            try {
                System.out.println("[Flarum] Attempting user creation: " + username);
                ResponseEntity<Map> createResp = restTemplate.postForEntity(flarumApiUrl + "/users", createEntity, Map.class);
                System.out.println("[Flarum] Create user status: " + createResp.getStatusCode());

                ResponseEntity<Map> tokenResp = restTemplate.postForEntity(
                        flarumApiUrl + "/token", tokenEntity, Map.class);
                System.out.println("[Flarum] Token after create status: " + tokenResp.getStatusCode());
                if (tokenResp.getStatusCode().is2xxSuccessful()) {
                    rememberToken = (String) tokenResp.getBody().get("token");
                    System.out.println("[Flarum] Token after create received");
                }
            } catch (Exception e) {
                System.err.println("[Flarum] User creation failed: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            }
        }

        if (rememberToken != null && response != null) {
            Cookie flarumCookie = new Cookie("flarum_remember", rememberToken);
            flarumCookie.setHttpOnly(true);
            flarumCookie.setSecure(true);
            flarumCookie.setPath("/");
            flarumCookie.setMaxAge(30 * 24 * 60 * 60);
            response.addCookie(flarumCookie);
            System.out.println("[Flarum] Cookie set successfully for " + username);
        } else {
            System.out.println("[Flarum] No token or response null for " + username);
        }
    }

    @PostMapping("/signup")
    ResponseEntity<?> signup(@RequestBody SignupRequest signupRequest, HttpServletResponse response) {
        if (userRepository.existsUserByUsername(signupRequest.getUsername())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("chose different username");
        }
        if (userRepository.existsUserByEmail(signupRequest.getEmail())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("chose different email");
        }
        User user = new User();
        user.setUsername(signupRequest.getUsername());
        user.setEmail(signupRequest.getEmail());
        user.setPassword(passwordEncoder.encode(signupRequest.getPassword()));
        userRepository.save(user);
        syncWithFlarum(
                signupRequest.getUsername(),
                signupRequest.getEmail(),
                signupRequest.getPassword(),
                response
        );
        return ResponseEntity.ok("Success");
    }

    @PostMapping("/signin")
    ResponseEntity<?> signin(@RequestBody SigninRequest signinRequest, HttpServletResponse response) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            signinRequest.getUsername(),
                            signinRequest.getPassword()
                    )
            );

            SecurityContextHolder.getContext().setAuthentication(auth);
            String token = jwtCore.generateToken(auth);

            Cookie jwtCookie = new Cookie("jwtToken", token);
            jwtCookie.setHttpOnly(true);
            jwtCookie.setSecure(true);
            jwtCookie.setPath("/");
            jwtCookie.setMaxAge(48 * 60 * 60);
            response.addCookie(jwtCookie);

            syncWithFlarum(
                    signinRequest.getUsername(),
                    null,
                    signinRequest.getPassword(),
                    response
            );

            return ResponseEntity.ok(new JwtResponse(token));

        } catch (BadCredentialsException e) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Неверные учетные данные"));
        }
    }

    @PostMapping("/signout")
    ResponseEntity<?> signout(HttpServletResponse response) {
        logout(response);
        return ResponseEntity.ok("Logged out");
    }

    @GetMapping("/signout")
    public void signoutGet(HttpServletResponse response) throws IOException {
        logout(response);
        response.sendRedirect("/");
    }


    private void logout(HttpServletResponse response) {
        Cookie jwtCookie = new Cookie("jwtToken", null);
        jwtCookie.setMaxAge(0);
        jwtCookie.setPath("/");
        response.addCookie(jwtCookie);

        Cookie flarumRemember = new Cookie("flarum_remember", null);
        flarumRemember.setMaxAge(0);
        flarumRemember.setPath("/");
        response.addCookie(flarumRemember);

        Cookie flarumSession = new Cookie("flarum_session", null);
        flarumSession.setMaxAge(0);
        flarumSession.setPath("/");
        response.addCookie(flarumSession);
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Token " + flarumApiKey);
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<String> entity = new HttpEntity<>(headers);

            restTemplate.exchange(
                    flarumApiUrl + "/token",
                    HttpMethod.DELETE,
                    entity,
                    String.class
            );
        } catch (Exception e) {
            System.err.println("Forum logout fail: " + e.getMessage());
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(@AuthenticationPrincipal UserDetailsImpl userDetails) {
        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return ResponseEntity.ok(Map.of(
                "sub", userDetails.getUsername(),
                "email", userDetails.getEmail()
        ));
    }

    record JwtResponse(String token) {}
    record ErrorResponse(String message) {}
}