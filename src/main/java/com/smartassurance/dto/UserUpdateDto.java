package com.smartassurance.dto;

import com.smartassurance.entity.enums.Role;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserUpdateDto {
    private String username;
    private String email;
    @Size(max = 72) // limite de BCrypt
    private String password;
    private Role role;
}