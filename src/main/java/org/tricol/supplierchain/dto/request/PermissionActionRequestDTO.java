package org.tricol.supplierchain.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.tricol.supplierchain.enums.PermissionName;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PermissionActionRequestDTO {

    @NotNull(message = "L'ID de l'utilisateur est obligatoire")
    private Long userId;

    @NotNull(message = "La permission est obligatoire")
    private PermissionName permission;
}

