package com.pelmeshkin.webAuth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class SkinService {

    @Value("${skin.storage.path:./skins}")
    private String skinStoragePath;

    @Autowired
    private SkinRepository skinRepository;

    @Autowired
    private UserRepository userRepository;

    @Transactional
    public Skin uploadSkin(String username, MultipartFile file, String skinType) throws IOException {
        // Валидация
        validateSkinFile(file);

        // Находим пользователя (используем ваш метод)
        User user = userRepository.findDistinctByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Создаём директорию для скинов
        Path skinDir = Paths.get(skinStoragePath);
        Files.createDirectories(skinDir);

        // Проверяем, есть ли уже скин
        Optional<Skin> existingSkin = skinRepository.findByUser(user);

        Skin skin;
        String fileName;

        if (existingSkin.isPresent()) {
            // Удаляем старый файл
            skin = existingSkin.get();
            Path oldFile = skinDir.resolve(skin.getFileName());
            Files.deleteIfExists(oldFile);

            // Генерируем новое имя
            fileName = UUID.randomUUID().toString() + ".png";
            skin.setFileName(fileName);
            skin.setSkinType(skinType);
            skin.setUploadedAt(LocalDateTime.now());
        } else {
            // Создаём новый скин
            fileName = UUID.randomUUID().toString() + ".png";
            skin = new Skin();
            skin.setUser(user);
            skin.setFileName(fileName);
            skin.setSkinType(skinType);
            skin.setUploadedAt(LocalDateTime.now());
        }

        // Сохраняем файл
        Path filePath = skinDir.resolve(fileName);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        return skinRepository.save(skin);
    }

    public byte[] getSkin(String username) throws IOException {
        Skin skin = skinRepository.findByUserUsername(username).orElse(null);

        if (skin == null) {
            return null;
        }

        Path skinPath = Paths.get(skinStoragePath, skin.getFileName());

        if (!Files.exists(skinPath)) {
            return null;
        }

        return Files.readAllBytes(skinPath);
    }

    public Skin getSkinEntity(String username) {
        return skinRepository.findByUserUsername(username).orElse(null);
    }

    @Transactional
    public void deleteSkin(String username) throws IOException {
        User user = userRepository.findDistinctByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Optional<Skin> skin = skinRepository.findByUser(user);

        if (skin.isPresent()) {
            // Удаляем файл
            Path skinPath = Paths.get(skinStoragePath, skin.get().getFileName());
            Files.deleteIfExists(skinPath);

            // Удаляем запись из БД
            skinRepository.delete(skin.get());
        }
    }

    private void validateSkinFile(MultipartFile file) throws IOException {
        // Проверка размера (макс 2MB)
        if (file.getSize() > 2 * 1024 * 1024) {
            throw new IllegalArgumentException("Файл слишком большой (макс 2MB)");
        }

        // Проверка формата
        if (!"image/png".equals(file.getContentType())) {
            throw new IllegalArgumentException("Только PNG файлы");
        }

        // Проверка разрешения
        BufferedImage image = ImageIO.read(file.getInputStream());
        if (image == null) {
            throw new IllegalArgumentException("Невалидное изображение");
        }

        int width = image.getWidth();
        int height = image.getHeight();

        if (width != 64 || (height != 64 && height != 32)) {
            throw new IllegalArgumentException("Скин должен быть 64x64 или 64x32 пикселей");
        }
    }
}