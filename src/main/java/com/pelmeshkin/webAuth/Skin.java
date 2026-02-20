package com.pelmeshkin.webAuth;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "skins")
@Data
public class Skin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", unique = true)
    private User user;

    @Column(name = "file_name")
    private String fileName;  

    @Column(name = "skin_type")
    private String skinType;  

    @Column(name = "uploaded_at")
    private LocalDateTime uploadedAt;
}