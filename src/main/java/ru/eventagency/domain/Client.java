package ru.eventagency.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name="clients")
public class Client {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="full_name", nullable=false, length=120) private String fullName;
    @Column(nullable=false, unique=true, length=160) private String email;
    @Column(nullable=false, unique=true, length=30) private String phone;
    @Column(name="created_at", nullable=false) private LocalDateTime createdAt = LocalDateTime.now();
    public Client() {}
    public Long getId(){return id;} public void setId(Long id){this.id=id;}
    public String getFullName(){return fullName;} public void setFullName(String v){fullName=v;}
    public String getEmail(){return email;} public void setEmail(String v){email=v;}
    public String getPhone(){return phone;} public void setPhone(String v){phone=v;}
}
