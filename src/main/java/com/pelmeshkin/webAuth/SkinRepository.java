package com.pelmeshkin.webAuth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SkinRepository extends JpaRepository<Skin, Long> {
    Optional<Skin> findByUser(User user);
    Optional<Skin> findByUserUsername(String username);
}
