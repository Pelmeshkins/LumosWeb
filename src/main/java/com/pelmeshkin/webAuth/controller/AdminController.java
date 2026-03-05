package com.pelmeshkin.webAuth.controller;

import com.pelmeshkin.webAuth.User;
import com.pelmeshkin.webAuth.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RestTemplate restTemplate;

    @GetMapping
    public String getAdminPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            Model model
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<User> usersPage;

        if (search != null && !search.isEmpty()) {
            usersPage = userRepository.findByUsernameContainingOrEmailContaining(search, search, pageable);
        } else {
            usersPage = userRepository.findAll(pageable);
        }

        List<User> users = usersPage.getContent();

        long onlineUsers = 0;
        try {
            ResponseEntity<Integer> response = restTemplate.getForEntity(
                    "http://localhost:8080/api/checkOnline",
                    Integer.class
            );
            onlineUsers = response.getBody() != null ? response.getBody() : 0;
        } catch (Exception e) {
            System.err.println("Failed to get online count: " + e.getMessage());
        }

        long totalUsers = userRepository.count();
        long blockedUsers = userRepository.findAll().stream().filter(User::isBlocked).count();

        model.addAttribute("users", users);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", usersPage.getTotalPages());
        model.addAttribute("totalElements", usersPage.getTotalElements());
        model.addAttribute("size", size);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("onlineUsers", onlineUsers);
        model.addAttribute("blockedUsers", blockedUsers);
        model.addAttribute("search", search != null ? search : "");

        return "admin";
    }

    @GetMapping("/user/{id}")
    @ResponseBody
    public ResponseEntity<?> getUser(@PathVariable Long id) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }

        Map<String, Object> userData = new HashMap<>();
        userData.put("id", user.getId());
        userData.put("username", user.getUsername());
        userData.put("email", user.getEmail());
        userData.put("role", user.getRole().name().replace("ROLE_", "").toLowerCase());
        userData.put("balance", user.getBalance());
        userData.put("blocked", user.isBlocked());
        userData.put("createdAt", user.getCreatedAt());

        return ResponseEntity.ok(userData);
    }

    @PostMapping("/user/{id}/edit")
    @ResponseBody
    public ResponseEntity<?> editUser(
            @PathVariable Long id,
            @RequestBody UserEditRequest request
    ) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }

        if (request.email != null && !request.email.isEmpty()) {
            user.setEmail(request.email);
        }

        if (request.role != null && !request.role.isEmpty()) {
            try {
                user.setRole(User.Role.valueOf("ROLE_" + request.role.toUpperCase()));
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().body("Invalid role");
            }
        }

        if (request.balance != null) {
            user.setBalance(request.balance);
        }

        userRepository.save(user);
        return ResponseEntity.ok(Map.of("message", "User updated successfully"));
    }

    @PostMapping("/user/{id}/block")
    @ResponseBody
    public ResponseEntity<?> blockUser(@PathVariable Long id) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }

        user.setBlocked(!user.isBlocked());
        userRepository.save(user);

        return ResponseEntity.ok(Map.of(
                "blocked", user.isBlocked(),
                "message", user.isBlocked() ? "User blocked successfully" : "User unblocked successfully"
        ));
    }

    @DeleteMapping("/user/{id}")
    @ResponseBody
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        User user = userRepository.findById(id).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }

        userRepository.delete(user);
        return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
    }

    record UserEditRequest(String email, String role, Integer balance) {}
}