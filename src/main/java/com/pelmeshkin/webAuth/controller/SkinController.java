package com.pelmeshkin.webAuth.controller;

import com.pelmeshkin.webAuth.Skin;
import com.pelmeshkin.webAuth.SkinService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.Principal;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/skin")
public class SkinController {

    @Autowired
    private SkinService skinService;

    @PostMapping("/upload")
    public ResponseEntity<?> uploadSkin(
            @RequestParam("file") MultipartFile file,
            @RequestParam("skinType") String skinType,
            Principal principal
    ) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Not authenticated");
        }

        try {
            Skin skin = skinService.uploadSkin(principal.getName(), file, skinType);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Скин успешно загружен");
            response.put("skinType", skin.getSkinType());
            response.put("uploadedAt", skin.getUploadedAt());

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Ошибка загрузки файла");
        }
    }

    @GetMapping("/download")
    public ResponseEntity<byte[]> downloadSkin(Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            byte[] skinData = skinService.getSkin(principal.getName());

            if (skinData == null) {
                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_PNG)
                    .header("Content-Disposition", "attachment; filename=skin.png")
                    .body(skinData);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{username}")
    public ResponseEntity<byte[]> getSkin(@PathVariable String username) {
        try {
            byte[] skinData = skinService.getSkin(username);

            if (skinData == null) {
                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_PNG)
                    .body(skinData);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/info")
    public ResponseEntity<?> getSkinInfo(Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Skin skin = skinService.getSkinEntity(principal.getName());

        if (skin == null) {
            return ResponseEntity.ok(Map.of("hasSkin", false));
        }

        Map<String, Object> info = new HashMap<>();
        info.put("hasSkin", true);
        info.put("skinType", skin.getSkinType());
        info.put("uploadedAt", skin.getUploadedAt());
        info.put("fileName", skin.getFileName());

        return ResponseEntity.ok(info);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<?> deleteSkin(Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            skinService.deleteSkin(principal.getName());
            return ResponseEntity.ok("Скин удалён");
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Ошибка удаления скина");
        }
    }
}