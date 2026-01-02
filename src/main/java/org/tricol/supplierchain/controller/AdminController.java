package org.tricol.supplierchain.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.tricol.supplierchain.dto.request.AssignRoleRequestDTO;
import org.tricol.supplierchain.dto.request.PermissionActionRequestDTO;
import org.tricol.supplierchain.dto.response.UserResponseDTO;
import org.tricol.supplierchain.entity.UserApp;
import org.tricol.supplierchain.enums.PermissionName;
import org.tricol.supplierchain.service.inter.PermissionService;
import org.tricol.supplierchain.service.inter.UserService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    private final PermissionService permissionService;
    private final UserService userService;

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ResponseEntity<List<UserResponseDTO>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ResponseEntity<UserResponseDTO> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @PostMapping("/users/assign-role")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ResponseEntity<String> assignRole(
            @Valid @RequestBody AssignRoleRequestDTO request,
            @AuthenticationPrincipal UserApp currentUser
    ) {
        permissionService.assignRoleToUser(request.getUserId(), request.getRole(), currentUser.getId());
        return ResponseEntity.ok("Rôle assigné avec succès");
    }

    @PostMapping("/users/grant-permission")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ResponseEntity<String> grantPermission(
            @Valid @RequestBody PermissionActionRequestDTO request,
            @AuthenticationPrincipal UserApp currentUser
    ) {
        permissionService.grantPermission(request.getUserId(), request.getPermission(), currentUser.getId());
        return ResponseEntity.ok("Permission accordée avec succès");
    }

    @PostMapping("/users/revoke-permission")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ResponseEntity<String> revokePermission(
            @Valid @RequestBody PermissionActionRequestDTO request,
            @AuthenticationPrincipal UserApp currentUser
    ) {
        permissionService.revokePermission(request.getUserId(), request.getPermission(), currentUser.getId());
        return ResponseEntity.ok("Permission révoquée avec succès");
    }

    @DeleteMapping("/users/{userId}/permissions/{permissionName}")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ResponseEntity<String> removeCustomPermission(
            @PathVariable Long userId,
            @PathVariable String permissionName,
            @AuthenticationPrincipal UserApp currentUser
    ) {
        permissionService.removeCustomPermission(
                userId,
                PermissionName.valueOf(permissionName),
                currentUser.getId()
        );
        return ResponseEntity.ok("Permission personnalisée supprimée avec succès");
    }
}
