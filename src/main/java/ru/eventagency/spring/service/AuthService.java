package ru.eventagency.spring.service;
import ru.eventagency.domain.*;import ru.eventagency.dto.AuthDtos.*;import ru.eventagency.error.ApiException;
import ru.eventagency.security.JwtService;import ru.eventagency.spring.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.time.*;import java.util.*;
@Service
public class AuthService {
 private final UserAccountRepository users;private final RefreshSessionRepository refreshes;private final AuditEventRepository audits;
 private final PasswordEncoder encoder;private final JwtService jwt;private final long refreshDays;
 public AuthService(UserAccountRepository users,RefreshSessionRepository refreshes,AuditEventRepository audits,PasswordEncoder encoder,JwtService jwt,@Value("${app.jwt.refresh-days}")long refreshDays){this.users=users;this.refreshes=refreshes;this.audits=audits;this.encoder=encoder;this.jwt=jwt;this.refreshDays=refreshDays;}
 private String hash(String token){try{var d=MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));var b=new StringBuilder();for(byte x:d)b.append(String.format("%02x",x));return b.toString();}catch(Exception e){throw new RuntimeException(e);}}
 private String passwordPolicy(String p){if(p==null||p.length()<12||p.chars().filter(Character::isDigit).count()<1||p.chars().filter(Character::isUpperCase).count()<1||p.chars().filter(Character::isLowerCase).count()<1)return "Пароль должен быть не короче 12 символов и содержать верхний, нижний регистр и цифру";return null;}
 @Transactional public TokenResponse login(LoginRequest r,String cid){
  var u=users.findByEmailIgnoreCase(r.email()).orElse(null);
  if(u==null||!u.isActive()){audit(null,"LOGIN_FAILED","UserAccount",null,cid,"Неудачный вход");throw new ApiException(HttpStatus.UNAUTHORIZED,"Неверный логин или пароль");}
  if(u.getLockedUntil()!=null&&u.getLockedUntil().isAfter(LocalDateTime.now()))throw new ApiException(HttpStatus.UNAUTHORIZED,"Аккаунт временно заблокирован");
  if(!encoder.matches(r.password(),u.getPasswordHash())){u.setFailedAttempts(u.getFailedAttempts()+1);if(u.getFailedAttempts()>=5){u.setLockedUntil(LocalDateTime.now().plusMinutes(15));u.setFailedAttempts(0);}users.save(u);audit(u,"LOGIN_FAILED","UserAccount",u.getId().toString(),cid,"Неудачный вход");throw new ApiException(HttpStatus.UNAUTHORIZED,"Неверный логин или пароль");}
  u.setFailedAttempts(0);u.setLockedUntil(null);users.save(u);audit(u,"LOGIN","UserAccount",u.getId().toString(),cid,"Вход выполнен");
  return issue(u,cid);
 }
 @Transactional public TokenResponse issue(UserAccount u,String cid){
  String access=jwt.createAccessToken(u.getId(),u.getEmail(),u.getRoles().stream().map(Role::getCode).toList());
  String raw=UUID.randomUUID()+"."+UUID.randomUUID();RefreshSession s=new RefreshSession();s.setId(UUID.randomUUID());s.setUser(u);s.setTokenHash(hash(raw));s.setExpiresAt(LocalDateTime.now().plusDays(refreshDays));refreshes.save(s);
  return new TokenResponse(access,raw,jwt.accessMinutes()*60);
 }
 @Transactional public TokenResponse refresh(RefreshRequest r,String cid){var s=refreshes.findByTokenHash(hash(r.refreshToken())).orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"Недействительный refresh-токен"));if(s.getRevokedAt()!=null||s.getExpiresAt().isBefore(LocalDateTime.now()))throw new ApiException(HttpStatus.UNAUTHORIZED,"Refresh-токен истёк");s.setRevokedAt(LocalDateTime.now());refreshes.save(s);return issue(s.getUser(),cid);}
 @Transactional public void logout(RefreshRequest r){var s=refreshes.findByTokenHash(hash(r.refreshToken())).orElse(null);if(s!=null){s.setRevokedAt(LocalDateTime.now());refreshes.save(s);}}
 @Transactional public void changePassword(String email,ChangePasswordRequest r){var u=users.findByEmailIgnoreCase(email).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Пользователь не найден"));if(!encoder.matches(r.oldPassword(),u.getPasswordHash()))throw new ApiException(HttpStatus.BAD_REQUEST,"Неверный текущий пароль");String policy=passwordPolicy(r.newPassword());if(policy!=null)throw new ApiException(HttpStatus.BAD_REQUEST,policy);u.setPasswordHash(encoder.encode(r.newPassword()));u.setTemporaryPassword(false);users.save(u);}
 public UserAccount me(String email){return users.findByEmailIgnoreCase(email).orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"Пользователь не найден"));}
 public void audit(UserAccount u,String type,String entity,String id,String cid,String description){var e=new AuditEvent();e.setId(UUID.randomUUID());e.setUser(u);e.setEventType(type);e.setEntityType(entity);e.setEntityId(id);e.setCorrelationId(cid);e.setDescription(description);audits.save(e);}
}
