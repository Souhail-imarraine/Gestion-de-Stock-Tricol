package org.tricol.supplierchain.service.inter;

import org.tricol.supplierchain.enums.PermissionName;
import org.tricol.supplierchain.enums.RoleName;

public interface PermissionService {
    void assignRoleToUser(Long userId, RoleName roleName, Long adminId);
    void grantPermission(Long userId, PermissionName permissionName, Long adminId);
    void revokePermission(Long userId, PermissionName permissionName, Long adminId);
    void removeCustomPermission(Long userId, PermissionName permissionName, Long adminId);
}
