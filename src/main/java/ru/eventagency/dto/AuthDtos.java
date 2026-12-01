package ru.eventagency.dto;
import jakarta.validation.constraints.*;
import java.util.Set;
public class AuthDtos {
 public record LoginRequest(@NotBlank @Email String email,@NotBlank String password){}
 public record TokenResponse(String accessToken,String refreshToken,Long expiresIn){}
 public record RefreshRequest(@NotBlank String refreshToken){}
 public record ChangePasswordRequest(@NotBlank @Size(min=12,max=100) String oldPassword,@NotBlank @Size(min=12,max=100) String newPassword){}
 public record UserRequest(@NotBlank @Email String email,@NotBlank @Size(max=120) String name,
  @Size(min=12,max=100) String password,Set<String> roles,@NotNull Boolean active){}
 public record UserResponse(String id,String email,String name,Set<String> roles,Boolean active,Boolean temporaryPassword){}
 public record NoteRequest(@NotBlank @Size(max=2000) String content,Boolean pinned){}
}
