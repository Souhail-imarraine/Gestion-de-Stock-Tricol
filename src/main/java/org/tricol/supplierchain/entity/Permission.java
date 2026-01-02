package org.tricol.supplierchain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.tricol.supplierchain.enums.PermissionName;

@Entity
@Table(name = "permissions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Permission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 50)
    private PermissionName name;

    @Column(length = 255)
    private String description;
}
