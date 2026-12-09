package com.infosys.procurement.auth.dto;

import com.infosys.procurement.auth.Role;
import com.infosys.procurement.auth.User;

import java.time.LocalDateTime;

public record UserResponse(
    Long id,
    String email,
    String name,
    Role role,
    boolean active,
    String department,
    LocalDateTime createdAt
) {
    public static UserResponse fromEntity(User user) {
        return new UserResponse(
            user.getId(),
            user.getEmail(),
            user.getName(),
            user.getRole(),
            user.isActive(),
            user.getDepartment(),
            user.getCreatedAt()
        );
    }
}
