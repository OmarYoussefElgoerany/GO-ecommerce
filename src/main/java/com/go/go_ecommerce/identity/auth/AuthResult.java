package com.go.go_ecommerce.identity.auth;

import com.go.go_ecommerce.identity.auth.dto.AuthResponse;

record AuthResult(AuthResponse response, String rawRefreshToken) {}
