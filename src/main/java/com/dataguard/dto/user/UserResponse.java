
package com.dataguard.dto.user;

import com.dataguard.entity.Role;

public record UserResponse(
    Long id,
    String name,
    String email,
    Role role,
    boolean enabled
) {}
