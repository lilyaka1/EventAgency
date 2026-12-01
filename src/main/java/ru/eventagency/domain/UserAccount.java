package ru.eventagency.domain;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;
@Entity @Table(name="user_accounts")
public class UserAccount {
    @Id private UUID id;
    @Column(nullable=false,unique=true,length=160) private String email;
    @Column(nullable=false,length=120) private String name;
    @Column(name="password_hash",nullable=false,length=100) private String passwordHash;
    @Column(nullable=false) private boolean active=true;
    @Column(name="temporary_password",nullable=false) private boolean temporaryPassword=true;
    @Column(name="failed_attempts",nullable=false) private int failedAttempts;
    @Column(name="locked_until") private LocalDateTime lockedUntil;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    @Column(name="updated_at",nullable=false) private LocalDateTime updatedAt=LocalDateTime.now();
    @ManyToMany(fetch=FetchType.EAGER)
    @JoinTable(name="user_roles",joinColumns=@JoinColumn(name="user_id"),inverseJoinColumns=@JoinColumn(name="role_id"))
    private Set<Role> roles=new HashSet<>();
    public UserAccount(){}
    public UUID getId(){return id;} public void setId(UUID v){id=v;}
    public String getEmail(){return email;} public void setEmail(String v){email=v;}
    public String getName(){return name;} public void setName(String v){name=v;}
    public String getPasswordHash(){return passwordHash;} public void setPasswordHash(String v){passwordHash=v;}
    public boolean isActive(){return active;} public void setActive(boolean v){active=v;}
    public boolean isTemporaryPassword(){return temporaryPassword;} public void setTemporaryPassword(boolean v){temporaryPassword=v;}
    public int getFailedAttempts(){return failedAttempts;} public void setFailedAttempts(int v){failedAttempts=v;}
    public LocalDateTime getLockedUntil(){return lockedUntil;} public void setLockedUntil(LocalDateTime v){lockedUntil=v;}
    public Set<Role> getRoles(){return roles;} public void setRoles(Set<Role> v){roles=v;}
}
