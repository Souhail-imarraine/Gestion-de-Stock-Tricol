package org.tricol.supplierchain.service.inter;

import org.tricol.supplierchain.dto.request.LoginRequestDTO;
import org.tricol.supplierchain.dto.request.RefreshTokenRequestDTO;
import org.tricol.supplierchain.dto.request.RegisterRequestDTO;
import org.tricol.supplierchain.dto.response.AuthResponseDTO;

public interface AuthService {
    AuthResponseDTO register(RegisterRequestDTO request);
    AuthResponseDTO login(LoginRequestDTO request);
    AuthResponseDTO refreshToken(RefreshTokenRequestDTO request);
    void logout(String token);
}
