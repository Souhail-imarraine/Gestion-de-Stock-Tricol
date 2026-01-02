package org.tricol.supplierchain.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.tricol.supplierchain.entity.*;
import org.tricol.supplierchain.enums.PermissionName;
import org.tricol.supplierchain.enums.RoleName;
import org.tricol.supplierchain.exception.ResourceNotFoundException;
import org.tricol.supplierchain.repository.*;

import org.tricol.supplierchain.service.inter.PermissionService;

@Service
@RequiredArgsConstructor
public class PermissionServiceImpl implements PermissionService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserPermissionRepository userPermissionRepository;
    private final AuditLogService auditLogService;

    @Override
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Transactional
    public void assignRoleToUser(Long userId, RoleName roleName, Long adminId) {
        UserApp user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé avec l'id: " + userId));
        RoleApp role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Rôle non trouvé: " + roleName));

        user.setRole(role);
        userRepository.save(user);

        auditLogService.log("ROLE_ASSIGNED", adminId,
                "Rôle " + roleName + " assigné à l'utilisateur " + user.getUsername());
    }

    @Override
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Transactional
    public void grantPermission(Long userId, PermissionName permissionName, Long adminId) {
        UserApp user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé avec l'id: " + userId));
        Permission permission = permissionRepository.findByName(permissionName)
                .orElseThrow(() -> new ResourceNotFoundException("Permission non trouvée: " + permissionName));

        UserPermission userPermission = userPermissionRepository
                .findByUserAndPermission(user, permission)
                .orElse(UserPermission.builder()
                        .user(user)
                        .permission(permission)
                        .build());

        userPermission.setGranted(true);
        userPermission.setGrantedBy(adminId);
        userPermissionRepository.save(userPermission);

        auditLogService.log("PERMISSION_GRANTED", adminId,
                "Permission " + permissionName + " accordée à " + user.getUsername());
    }

    @Override
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Transactional
    public void revokePermission(Long userId, PermissionName permissionName, Long adminId) {
        UserApp user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé avec l'id: " + userId));
        Permission permission = permissionRepository.findByName(permissionName)
                .orElseThrow(() -> new ResourceNotFoundException("Permission non trouvée: " + permissionName));

        UserPermission userPermission = userPermissionRepository
                .findByUserAndPermission(user, permission)
                .orElse(UserPermission.builder()
                        .user(user)
                        .permission(permission)
                        .build());

        userPermission.setGranted(false);
        userPermission.setGrantedBy(adminId);
        userPermissionRepository.save(userPermission);

        auditLogService.log("PERMISSION_REVOKED", adminId,
                "Permission " + permissionName + " retirée à " + user.getUsername());
    }

    @Override
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Transactional
    public void removeCustomPermission(Long userId, PermissionName permissionName, Long adminId) {
        UserApp user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur non trouvé avec l'id: " + userId));
        Permission permission = permissionRepository.findByName(permissionName)
                .orElseThrow(() -> new ResourceNotFoundException("Permission non trouvée: " + permissionName));

        userPermissionRepository.deleteByUserAndPermission(user, permission);

        auditLogService.log("CUSTOM_PERMISSION_REMOVED", adminId,
                "Permission personnalisée " + permissionName + " supprimée pour " + user.getUsername());
    }
}
