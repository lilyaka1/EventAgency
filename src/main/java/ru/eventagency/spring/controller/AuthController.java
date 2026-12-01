package ru.eventagency.spring.controller;
import ru.eventagency.dto.AuthDtos.*;
import ru.eventagency.spring.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/auth")
public class AuthController {
 private final AuthService auth;public AuthController(AuthService auth){this.auth=auth;}
 private String cid(HttpServletRequest r){Object v=r.getAttribute("correlationId");return v==null?null:v.toString();}
 @PostMapping("/login") public TokenResponse login(@Valid @RequestBody LoginRequest r,HttpServletRequest h){return auth.login(r,cid(h));}
 @PostMapping("/refresh") public TokenResponse refresh(@Valid @RequestBody RefreshRequest r,HttpServletRequest h){return auth.refresh(r,cid(h));}
 @PostMapping("/logout") public void logout(@Valid @RequestBody RefreshRequest r){auth.logout(r);}
 @GetMapping("/me") public UserResponse me(Authentication a){var u=auth.me((String)a.getPrincipal());return new UserResponse(u.getId().toString(),u.getEmail(),u.getName(),u.getRoles().stream().map(x->x.getCode()).collect(java.util.stream.Collectors.toSet()),u.isActive(),u.isTemporaryPassword());}
 @PostMapping("/password") public void password(@Valid @RequestBody ChangePasswordRequest r,Authentication a){auth.changePassword((String)a.getPrincipal(),r);}
}
