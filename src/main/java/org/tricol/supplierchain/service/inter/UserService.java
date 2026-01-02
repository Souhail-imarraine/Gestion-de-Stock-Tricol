package org.tricol.supplierchain.service.inter;

import org.tricol.supplierchain.dto.response.UserResponseDTO;

import java.util.List;

public interface UserService {
    List<UserResponseDTO> getAllUsers();
    UserResponseDTO getUserById(Long id);
}

