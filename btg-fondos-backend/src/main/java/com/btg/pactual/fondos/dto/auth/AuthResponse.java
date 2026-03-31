package com.btg.pactual.fondos.dto.auth;

import com.btg.pactual.fondos.model.Role;

public record AuthResponse(
        String token,
        String clientId,
        String name,
        String email,
        Role role,
        boolean bootstrapAdmin
) {
}
