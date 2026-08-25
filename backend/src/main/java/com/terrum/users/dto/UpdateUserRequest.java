package com.terrum.users.dto;
import com.terrum.users.entity.UserRole;
import jakarta.validation.constraints.Size;
public record UpdateUserRequest(@Size(max=160) String fullName, UserRole role, Boolean enabled) {}
