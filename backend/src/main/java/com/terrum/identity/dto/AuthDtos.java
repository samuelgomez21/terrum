package com.terrum.identity.dto;
import com.terrum.users.entity.UserRole;
import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.UUID;
public class AuthDtos {
 public record TwoFactorVerifyRequest(@NotNull UUID challengeId,@NotBlank @Size(min=6,max=8) String code){}
 public record TwoFactorResendRequest(@NotNull UUID challengeId){}
 public record ForgotPasswordRequest(@NotBlank @Email @Size(max=180) String email){}
 public record ResetPasswordRequest(@NotBlank @Size(max=160) String token,@NotBlank @Size(min=10,max=80) String newPassword,@NotBlank @Size(min=10,max=80) String confirmPassword){}
 public record ChangePasswordRequest(@NotBlank @Size(max=80) String currentPassword,@NotBlank @Size(min=10,max=80) String newPassword,@NotBlank @Size(min=10,max=80) String confirmPassword){}
 public record AcceptInvitationRequest(@NotBlank @Size(max=160) String token,@NotBlank @Size(min=10,max=80) String password,@NotBlank @Size(min=10,max=80) String confirmPassword){}
 public record GenericMessageResponse(String message){}
 public record MeResponse(Long id,String fullName,String email,UserRole role,boolean enabled){}
}
