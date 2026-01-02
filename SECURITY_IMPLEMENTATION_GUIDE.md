# 🔐 Guide d'Implémentation de la Sécurité - Tricol Supplier Chain

## 📋 Table des Matières

1. [Vue d'Ensemble](#vue-densemble)
2. [Dépendances à Ajouter](#dépendances-à-ajouter)
3. [Entités de Sécurité](#entités-de-sécurité)
4. [Configuration Spring Security](#configuration-spring-security)
5. [Implémentation JWT](#implémentation-jwt)
6. [Gestion des Permissions Dynamiques](#gestion-des-permissions-dynamiques)
7. [Protection des Endpoints](#protection-des-endpoints)
8. [Système d'Audit](#système-daudit)
9. [Tests Unitaires](#tests-unitaires)
10. [Dockerisation](#dockerisation)
11. [CI/CD avec GitHub Actions](#cicd-avec-github-actions)

---

## 📖 Vue d'Ensemble

Ce guide détaille l'implémentation de la sécurité pour l'application Tricol Supplier Chain, une application Spring Boot 3.5.7 utilisant:
- **Spring Data JPA** avec MySQL
- **Liquibase** pour les migrations
- **MapStruct** pour le mapping
- **Lombok** pour la réduction du boilerplate

### Architecture Actuelle

```
src/main/java/org/tricol/supplierchain/
├── controller/
│   ├── FournisseurController.java      → /api/v1/fournisseurs
│   ├── ProduitController.java          → /api/v1/produits
│   ├── CommandeFournisseurController.java → /api/v1/commandes
│   ├── BonSortieController.java        → /api/v1/bonSorties
│   └── StockController.java            → /api/v1/stock
├── entity/
│   ├── Fournisseur.java
│   ├── Produit.java
│   ├── CommandeFournisseur.java
│   ├── BonSortie.java
│   └── ...
└── service/
    └── ...
```

---

## 📦 Dépendances à Ajouter

Ajouter dans `pom.xml`:

```xml
<!-- Spring Security -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>

<!-- JWT -->
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.12.3</version>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-impl</artifactId>
    <version>0.12.3</version>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-jackson</artifactId>
    <version>0.12.3</version>
    <scope>runtime</scope>
</dependency>

<!-- Spring Security Test -->
<dependency>
    <groupId>org.springframework.security</groupId>
    <artifactId>spring-security-test</artifactId>
    <scope>test</scope>
</dependency>
```

---

## 🗃️ Entités de Sécurité

### 1. Enum RoleName

```java
// src/main/java/org/tricol/supplierchain/enums/RoleName.java
package org.tricol.supplierchain.enums;

public enum RoleName {
    ADMIN,
    RESPONSABLE_ACHATS,
    MAGASINIER,
    CHEF_ATELIER
}
```

### 2. Enum PermissionName

```java
// src/main/java/org/tricol/supplierchain/enums/PermissionName.java
package org.tricol.supplierchain.enums;

public enum PermissionName {
    // Fournisseurs
    FOURNISSEUR_CREATE,
    FOURNISSEUR_UPDATE,
    FOURNISSEUR_DELETE,
    FOURNISSEUR_READ,
    
    // Produits
    PRODUIT_CREATE,
    PRODUIT_UPDATE,
    PRODUIT_DELETE,
    PRODUIT_READ,
    PRODUIT_CONFIGURE_SEUIL,
    
    // Commandes Fournisseurs
    COMMANDE_CREATE,
    COMMANDE_UPDATE,
    COMMANDE_VALIDATE,
    COMMANDE_CANCEL,
    COMMANDE_RECEIVE,
    COMMANDE_READ,
    
    // Stock & Lots
    STOCK_READ,
    STOCK_VALORISATION_FIFO,
    STOCK_HISTORIQUE,
    
    // Bons de Sortie
    BON_SORTIE_CREATE,
    BON_SORTIE_VALIDATE,
    BON_SORTIE_CANCEL,
    BON_SORTIE_READ,
    
    // Administration
    USER_MANAGE,
    AUDIT_VIEW
}
```

### 3. Entité RoleApp

```java
// src/main/java/org/tricol/supplierchain/entity/RoleApp.java
package org.tricol.supplierchain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.tricol.supplierchain.enums.RoleName;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "roles")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleApp {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true)
    private RoleName name;
    
    @Column(length = 255)
    private String description;
    
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "role_permissions",
        joinColumns = @JoinColumn(name = "role_id"),
        inverseJoinColumns = @JoinColumn(name = "permission_id")
    )
    private Set<Permission> permissions = new HashSet<>();
}
```

### 4. Entité Permission

```java
// src/main/java/org/tricol/supplierchain/entity/Permission.java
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
    @Column(nullable = false, unique = true)
    private PermissionName name;
    
    @Column(length = 255)
    private String description;
}
```

### 5. Entité UserApp

```java
// src/main/java/org/tricol/supplierchain/entity/UserApp.java
package org.tricol.supplierchain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Entity
@Table(name = "users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserApp implements UserDetails {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, unique = true)
    private String username;
    
    @Column(nullable = false, unique = true)
    private String email;
    
    @Column(nullable = false)
    private String password;
    
    @Column(name = "first_name")
    private String firstName;
    
    @Column(name = "last_name")
    private String lastName;
    
    @Column(nullable = false)
    private boolean enabled = true;
    
    @Column(name = "account_non_expired")
    private boolean accountNonExpired = true;
    
    @Column(name = "account_non_locked")
    private boolean accountNonLocked = true;
    
    @Column(name = "credentials_non_expired")
    private boolean credentialsNonExpired = true;
    
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "role_id")
    private RoleApp role; // Peut être null après inscription
    
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private Set<UserPermission> customPermissions = new HashSet<>();
    
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<GrantedAuthority> authorities = new HashSet<>();
        
        // Ajouter le rôle
        if (role != null) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getName().name()));
            
            // Ajouter les permissions du rôle
            role.getPermissions().forEach(permission -> 
                authorities.add(new SimpleGrantedAuthority(permission.getName().name()))
            );
        }
        
        // Gérer les permissions personnalisées
        for (UserPermission up : customPermissions) {
            SimpleGrantedAuthority authority = new SimpleGrantedAuthority(up.getPermission().getName().name());
            if (up.isGranted()) {
                authorities.add(authority);
            } else {
                authorities.remove(authority);
            }
        }
        
        return authorities;
    }
}
```

### 6. Entité UserPermission (Permissions Personnalisées)

```java
// src/main/java/org/tricol/supplierchain/entity/UserPermission.java
package org.tricol.supplierchain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_permissions", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"user_id", "permission_id"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPermission {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserApp user;
    
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "permission_id", nullable = false)
    private Permission permission;
    
    // true = permission accordée, false = permission retirée
    @Column(nullable = false)
    private boolean granted;
    
    @Column(name = "granted_by")
    private Long grantedBy; // ID de l'admin qui a fait la modification
    
    @Column(name = "granted_at")
    private LocalDateTime grantedAt;
    
    @PrePersist
    protected void onCreate() {
        grantedAt = LocalDateTime.now();
    }
}
```

### 7. Entité RefreshToken

```java
// src/main/java/org/tricol/supplierchain/entity/RefreshToken.java
package org.tricol.supplierchain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "refresh_tokens")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefreshToken {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, unique = true)
    private String token;
    
    @OneToOne
    @JoinColumn(name = "user_id", referencedColumnName = "id")
    private UserApp user;
    
    @Column(nullable = false)
    private Instant expiryDate;
    
    @Column(nullable = false)
    private boolean revoked = false;
}
```

---

## ⚙️ Configuration Spring Security

### 1. Ajouter les propriétés JWT dans application.properties

```properties
# JWT Configuration
jwt.secret=VotreCleSecreteTresLongueEtSecuriseeMinimum256BitsBase64Encoded
jwt.expiration=86400000
jwt.refresh-expiration=604800000
```

### 2. SecurityConfig

```java
// src/main/java/org/tricol/supplierchain/config/SecurityConfig.java
package org.tricol.supplierchain.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.tricol.supplierchain.security.JwtAuthenticationFilter;
import org.tricol.supplierchain.service.impl.UserDetailsServiceImpl;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {
    
    private final JwtAuthenticationFilter jwtAuthFilter;
    private final UserDetailsServiceImpl userDetailsService;
    
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth -> auth
                // Endpoints publics
                .requestMatchers("/api/v1/auth/**").permitAll()
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                
                // Protection par défaut
                .anyRequest().authenticated()
            )
            .authenticationProvider(authenticationProvider())
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        
        return http.build();
    }
    
    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }
    
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
    
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

---

## 🔑 Implémentation JWT

### 1. JwtService

```java
// src/main/java/org/tricol/supplierchain/security/JwtService.java
package org.tricol.supplierchain.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class JwtService {
    
    @Value("${jwt.secret}")
    private String secretKey;
    
    @Value("${jwt.expiration}")
    private long jwtExpiration;
    
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }
    
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }
    
    public String generateToken(UserDetails userDetails) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("authorities", userDetails.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .collect(Collectors.toList()));
        return generateToken(extraClaims, userDetails);
    }
    
    public String generateToken(Map<String, Object> extraClaims, UserDetails userDetails) {
        return Jwts.builder()
            .claims(extraClaims)
            .subject(userDetails.getUsername())
            .issuedAt(new Date(System.currentTimeMillis()))
            .expiration(new Date(System.currentTimeMillis() + jwtExpiration))
            .signWith(getSignInKey(), Jwts.SIG.HS256)
            .compact();
    }
    
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return (username.equals(userDetails.getUsername())) && !isTokenExpired(token);
    }
    
    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }
    
    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }
    
    private Claims extractAllClaims(String token) {
        return Jwts.parser()
            .verifyWith(getSignInKey())
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }
    
    private SecretKey getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
```

### 2. JwtAuthenticationFilter

```java
// src/main/java/org/tricol/supplierchain/security/JwtAuthenticationFilter.java
package org.tricol.supplierchain.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    
    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    
    @Override
    protected void doFilterInternal(
        @NonNull HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        
        final String authHeader = request.getHeader("Authorization");
        final String jwt;
        final String username;
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }
        
        jwt = authHeader.substring(7);
        username = jwtService.extractUsername(jwt);
        
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            UserDetails userDetails = this.userDetailsService.loadUserByUsername(username);
            
            if (jwtService.isTokenValid(jwt, userDetails)) {
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                    userDetails,
                    null,
                    userDetails.getAuthorities()
                );
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }
        filterChain.doFilter(request, response);
    }
}
```

### 3. AuthController

```java
// src/main/java/org/tricol/supplierchain/controller/AuthController.java
package org.tricol.supplierchain.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.tricol.supplierchain.dto.request.LoginRequestDTO;
import org.tricol.supplierchain.dto.request.RegisterRequestDTO;
import org.tricol.supplierchain.dto.request.RefreshTokenRequestDTO;
import org.tricol.supplierchain.dto.response.AuthResponseDTO;
import org.tricol.supplierchain.service.inter.AuthService;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    
    private final AuthService authService;
    
    @PostMapping("/register")
    public ResponseEntity<AuthResponseDTO> register(@Valid @RequestBody RegisterRequestDTO request) {
        return ResponseEntity.ok(authService.register(request));
    }
    
    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        return ResponseEntity.ok(authService.login(request));
    }
    
    @PostMapping("/refresh-token")
    public ResponseEntity<AuthResponseDTO> refreshToken(@Valid @RequestBody RefreshTokenRequestDTO request) {
        return ResponseEntity.ok(authService.refreshToken(request));
    }
    
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String token) {
        authService.logout(token);
        return ResponseEntity.ok().build();
    }
}
```

---

## 🛡️ Gestion des Permissions Dynamiques

### Service de Gestion des Permissions

```java
// src/main/java/org/tricol/supplierchain/service/impl/PermissionServiceImpl.java
package org.tricol.supplierchain.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.tricol.supplierchain.entity.*;
import org.tricol.supplierchain.enums.PermissionName;
import org.tricol.supplierchain.enums.RoleName;
import org.tricol.supplierchain.repository.*;

@Service
@RequiredArgsConstructor
public class PermissionServiceImpl {
    
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserPermissionRepository userPermissionRepository;
    private final AuditLogService auditLogService;
    
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Transactional
    public void assignRoleToUser(Long userId, RoleName roleName, Long adminId) {
        UserApp user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));
        RoleApp role = roleRepository.findByName(roleName)
            .orElseThrow(() -> new RuntimeException("Rôle non trouvé"));
        
        user.setRole(role);
        userRepository.save(user);
        
        // Log d'audit
        auditLogService.log("ROLE_ASSIGNED", adminId, 
            "Rôle " + roleName + " assigné à l'utilisateur " + user.getUsername());
    }
    
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Transactional
    public void grantPermission(Long userId, PermissionName permissionName, Long adminId) {
        UserApp user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));
        Permission permission = permissionRepository.findByName(permissionName)
            .orElseThrow(() -> new RuntimeException("Permission non trouvée"));
        
        UserPermission userPermission = UserPermission.builder()
            .user(user)
            .permission(permission)
            .granted(true)
            .grantedBy(adminId)
            .build();
        
        userPermissionRepository.save(userPermission);
        
        auditLogService.log("PERMISSION_GRANTED", adminId,
            "Permission " + permissionName + " accordée à " + user.getUsername());
    }
    
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Transactional
    public void revokePermission(Long userId, PermissionName permissionName, Long adminId) {
        UserApp user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));
        Permission permission = permissionRepository.findByName(permissionName)
            .orElseThrow(() -> new RuntimeException("Permission non trouvée"));
        
        // Créer ou mettre à jour avec granted = false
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
}
```

---

## 🔒 Protection des Endpoints

### Mapping des Permissions selon la Matrice

| Endpoint | Méthode | Permission | Rôles Autorisés |
|----------|---------|------------|-----------------|
| `/api/v1/fournisseurs` | POST, PUT, DELETE | FOURNISSEUR_CREATE, FOURNISSEUR_UPDATE, FOURNISSEUR_DELETE | ADMIN, RESP_ACHATS |
| `/api/v1/fournisseurs` | GET | FOURNISSEUR_READ | ADMIN, RESP_ACHATS, MAGASINIER |
| `/api/v1/produits` | POST, PUT, DELETE | PRODUIT_CREATE, PRODUIT_UPDATE, PRODUIT_DELETE | ADMIN, RESP_ACHATS |
| `/api/v1/produits` | GET | PRODUIT_READ | ADMIN, RESP_ACHATS, MAGASINIER, CHEF_ATELIER |
| `/api/v1/commandes` | POST, PUT | COMMANDE_CREATE, COMMANDE_UPDATE | ADMIN, RESP_ACHATS |
| `/api/v1/commandes/{id}/reception` | PUT | COMMANDE_RECEIVE | ADMIN, MAGASINIER |
| `/api/v1/commandes/{id}/valider` | PUT | COMMANDE_VALIDATE | ADMIN, RESP_ACHATS |
| `/api/v1/bonSorties` | POST | BON_SORTIE_CREATE | ADMIN, MAGASINIER, CHEF_ATELIER |
| `/api/v1/bonSorties/validation/{id}` | PUT | BON_SORTIE_VALIDATE | ADMIN, MAGASINIER |
| `/api/v1/bonSorties/annulation/{id}` | PUT | BON_SORTIE_CANCEL | ADMIN, MAGASINIER |
| `/api/v1/stock/valorisation` | GET | STOCK_VALORISATION_FIFO | ADMIN, RESP_ACHATS, MAGASINIER |

### Exemple: FournisseurController Sécurisé

```java
// src/main/java/org/tricol/supplierchain/controller/FournisseurController.java
package org.tricol.supplierchain.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.tricol.supplierchain.dto.request.FournisseurRequestDTO;
import org.tricol.supplierchain.dto.request.FournisseurUpdateDTO;
import org.tricol.supplierchain.dto.response.FournisseurResponseDTO;
import org.tricol.supplierchain.service.inter.FournisseurService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/fournisseurs")
@RequiredArgsConstructor
public class FournisseurController {

    private final FournisseurService fournisseurService;

    @PostMapping
    @PreAuthorize("hasAuthority('FOURNISSEUR_CREATE')")
    public ResponseEntity<FournisseurResponseDTO> createFournisseur(
            @Valid @RequestBody FournisseurRequestDTO fournisseurRequestDTO) {
        FournisseurResponseDTO response = fournisseurService.crerateFournisseur(fournisseurRequestDTO);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('FOURNISSEUR_READ')")
    public ResponseEntity<List<FournisseurResponseDTO>> getAllFournisseurs() {
        List<FournisseurResponseDTO> fournisseurs = fournisseurService.getAllFournisseurs();
        return ResponseEntity.ok(fournisseurs);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('FOURNISSEUR_DELETE')")
    public ResponseEntity<String> deleteFournisseur(@PathVariable Long id) {
        fournisseurService.deleteFournisseur(id);
        return ResponseEntity.ok("Fournisseur avec id " + id + " est supprimé");
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('FOURNISSEUR_READ')")
    public ResponseEntity<FournisseurResponseDTO> getFournisseur(@PathVariable Long id) {
        FournisseurResponseDTO fournisseur = fournisseurService.getFournisseur(id);
        return ResponseEntity.ok(fournisseur);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('FOURNISSEUR_UPDATE')")
    public ResponseEntity<FournisseurResponseDTO> updateFournisseur(
            @PathVariable Long id, 
            @Valid @RequestBody FournisseurUpdateDTO fournisseurUpdateDTO) {
        FournisseurResponseDTO updatedFournisseur = fournisseurService.modifieFournisseur(id, fournisseurUpdateDTO);
        return ResponseEntity.ok(updatedFournisseur);
    }
}
```

---

## 📝 Système d'Audit

### Entité AuditLog

```java
// src/main/java/org/tricol/supplierchain/entity/AuditLog.java
package org.tricol.supplierchain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String action;
    
    @Column(name = "user_id")
    private Long userId;
    
    @Column(length = 1000)
    private String details;
    
    @Column(name = "ip_address")
    private String ipAddress;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
```

### AuditLogService

```java
// src/main/java/org/tricol/supplierchain/service/impl/AuditLogService.java
package org.tricol.supplierchain.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.tricol.supplierchain.entity.AuditLog;
import org.tricol.supplierchain.repository.AuditLogRepository;

@Service
@RequiredArgsConstructor
public class AuditLogService {
    
    private final AuditLogRepository auditLogRepository;
    
    public void log(String action, Long userId, String details) {
        AuditLog log = AuditLog.builder()
            .action(action)
            .userId(userId)
            .details(details)
            .build();
        auditLogRepository.save(log);
    }
    
    public void log(String action, Long userId, String details, String ipAddress) {
        AuditLog log = AuditLog.builder()
            .action(action)
            .userId(userId)
            .details(details)
            .ipAddress(ipAddress)
            .build();
        auditLogRepository.save(log);
    }
}
```

---

## 🧪 Tests Unitaires

### Test AuthService

```java
// src/test/java/org/tricol/supplierchain/service/AuthServiceTest.java
package org.tricol.supplierchain.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.tricol.supplierchain.dto.request.RegisterRequestDTO;
import org.tricol.supplierchain.entity.UserApp;
import org.tricol.supplierchain.repository.UserRepository;
import org.tricol.supplierchain.security.JwtService;
import org.tricol.supplierchain.service.impl.AuthServiceImpl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    
    @Mock
    private UserRepository userRepository;
    
    @Mock
    private PasswordEncoder passwordEncoder;
    
    @Mock
    private JwtService jwtService;
    
    @Mock
    private AuthenticationManager authenticationManager;
    
    @InjectMocks
    private AuthServiceImpl authService;
    
    @Test
    void register_ShouldCreateUserWithoutRole() {
        // Given
        RegisterRequestDTO request = new RegisterRequestDTO();
        request.setUsername("testuser");
        request.setEmail("test@test.com");
        request.setPassword("password123");
        
        when(passwordEncoder.encode(any())).thenReturn("encodedPassword");
        when(userRepository.save(any(UserApp.class))).thenAnswer(i -> i.getArgument(0));
        when(jwtService.generateToken(any(UserApp.class))).thenReturn("jwt-token");
        
        // When
        var response = authService.register(request);
        
        // Then
        assertNotNull(response);
        verify(userRepository).save(argThat(user -> user.getRole() == null));
    }
}
```

---

## 🐳 Dockerisation

### Dockerfile

```dockerfile
# Dockerfile
FROM eclipse-temurin:17-jdk-alpine as build
WORKDIR /app
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .
COPY src src
RUN chmod +x mvnw
RUN ./mvnw clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### docker-compose.yml

```yaml
version: '3.8'
services:
  app:
    build: .
    ports:
      - "8080:8080"
    environment:
      - SPRING_DATASOURCE_URL=jdbc:mysql://db:3306/team_tricol_supplier_chain
      - SPRING_DATASOURCE_USERNAME=root
      - SPRING_DATASOURCE_PASSWORD=rootpassword
      - JWT_SECRET=VotreCleSecreteTresLongueEtSecurisee
    depends_on:
      - db
  
  db:
    image: mysql:8.0
    environment:
      - MYSQL_ROOT_PASSWORD=rootpassword
      - MYSQL_DATABASE=team_tricol_supplier_chain
    ports:
      - "3306:3306"
    volumes:
      - mysql_data:/var/lib/mysql

volumes:
  mysql_data:
```

---

## 🔄 CI/CD avec GitHub Actions

### .github/workflows/ci-cd.yml

```yaml
name: CI/CD Pipeline

on:
  push:
    branches: [ main, develop ]
  pull_request:
    branches: [ main ]

jobs:
  build:
    runs-on: ubuntu-latest
    
    steps:
    - uses: actions/checkout@v4
    
    - name: Set up JDK 17
      uses: actions/setup-java@v4
      with:
        java-version: '17'
        distribution: 'temurin'
        cache: maven
    
    - name: Build with Maven
      run: mvn clean verify
    
    - name: Run Tests
      run: mvn test
  
  docker:
    needs: build
    runs-on: ubuntu-latest
    if: github.ref == 'refs/heads/main'
    
    steps:
    - uses: actions/checkout@v4
    
    - name: Login to Docker Hub
      uses: docker/login-action@v3
      with:
        username: ${{ secrets.DOCKER_USERNAME }}
        password: ${{ secrets.DOCKER_PASSWORD }}
    
    - name: Build and Push Docker Image
      uses: docker/build-push-action@v5
      with:
        context: .
        push: true
        tags: ${{ secrets.DOCKER_USERNAME }}/tricol-supplier-chain:latest
```

### GitHub Secrets à Configurer

| Secret | Description |
|--------|-------------|
| `DOCKER_USERNAME` | Nom d'utilisateur Docker Hub |
| `DOCKER_PASSWORD` | Token d'accès Docker Hub |
| `JWT_SECRET` | Clé secrète JWT pour la production |

---

## 📋 Migration Liquibase

Ajouter le fichier de migration pour les tables de sécurité:

```xml
<!-- src/main/resources/db/changelog/changes/005-security-tables.sql -->
-- Création des tables de sécurité

CREATE TABLE permissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    FOREIGN KEY (role_id) REFERENCES roles(id),
    FOREIGN KEY (permission_id) REFERENCES permissions(id)
);

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    enabled BOOLEAN DEFAULT TRUE,
    account_non_expired BOOLEAN DEFAULT TRUE,
    account_non_locked BOOLEAN DEFAULT TRUE,
    credentials_non_expired BOOLEAN DEFAULT TRUE,
    role_id BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (role_id) REFERENCES roles(id)
);

CREATE TABLE user_permissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    granted BOOLEAN NOT NULL,
    granted_by BIGINT,
    granted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY unique_user_permission (user_id, permission_id),
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (permission_id) REFERENCES permissions(id)
);

CREATE TABLE refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token VARCHAR(500) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    expiry_date TIMESTAMP NOT NULL,
    revoked BOOLEAN DEFAULT FALSE,
    FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    action VARCHAR(100) NOT NULL,
    user_id BIGINT,
    details VARCHAR(1000),
    ip_address VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Insertion des permissions par défaut
INSERT INTO permissions (name, description) VALUES
('FOURNISSEUR_CREATE', 'Créer un fournisseur'),
('FOURNISSEUR_UPDATE', 'Modifier un fournisseur'),
('FOURNISSEUR_DELETE', 'Supprimer un fournisseur'),
('FOURNISSEUR_READ', 'Consulter les fournisseurs'),
('PRODUIT_CREATE', 'Créer un produit'),
('PRODUIT_UPDATE', 'Modifier un produit'),
('PRODUIT_DELETE', 'Supprimer un produit'),
('PRODUIT_READ', 'Consulter les produits'),
('PRODUIT_CONFIGURE_SEUIL', 'Configurer les seuils d''alerte'),
('COMMANDE_CREATE', 'Créer une commande'),
('COMMANDE_UPDATE', 'Modifier une commande'),
('COMMANDE_VALIDATE', 'Valider une commande'),
('COMMANDE_CANCEL', 'Annuler une commande'),
('COMMANDE_RECEIVE', 'Réceptionner une commande'),
('COMMANDE_READ', 'Consulter les commandes'),
('STOCK_READ', 'Consulter le stock'),
('STOCK_VALORISATION_FIFO', 'Voir la valorisation FIFO'),
('STOCK_HISTORIQUE', 'Consulter l''historique des mouvements'),
('BON_SORTIE_CREATE', 'Créer un bon de sortie'),
('BON_SORTIE_VALIDATE', 'Valider un bon de sortie'),
('BON_SORTIE_CANCEL', 'Annuler un bon de sortie'),
('BON_SORTIE_READ', 'Consulter les bons de sortie'),
('USER_MANAGE', 'Gérer les utilisateurs'),
('AUDIT_VIEW', 'Voir les logs d''audit');

-- Insertion des rôles
INSERT INTO roles (name, description) VALUES
('ADMIN', 'Administrateur système'),
('RESPONSABLE_ACHATS', 'Responsable des achats'),
('MAGASINIER', 'Magasinier'),
('CHEF_ATELIER', 'Chef d''atelier');

-- Attribution des permissions aux rôles selon la matrice
-- ADMIN (toutes les permissions)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.name = 'ADMIN';

-- RESPONSABLE_ACHATS
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.name = 'RESPONSABLE_ACHATS' 
AND p.name IN (
    'FOURNISSEUR_CREATE', 'FOURNISSEUR_UPDATE', 'FOURNISSEUR_DELETE', 'FOURNISSEUR_READ',
    'PRODUIT_CREATE', 'PRODUIT_UPDATE', 'PRODUIT_DELETE', 'PRODUIT_READ', 'PRODUIT_CONFIGURE_SEUIL',
    'COMMANDE_CREATE', 'COMMANDE_UPDATE', 'COMMANDE_VALIDATE', 'COMMANDE_CANCEL', 'COMMANDE_READ',
    'STOCK_READ', 'STOCK_VALORISATION_FIFO', 'STOCK_HISTORIQUE',
    'BON_SORTIE_READ'
);

-- MAGASINIER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.name = 'MAGASINIER' 
AND p.name IN (
    'FOURNISSEUR_READ',
    'PRODUIT_READ',
    'COMMANDE_RECEIVE', 'COMMANDE_READ',
    'STOCK_READ', 'STOCK_VALORISATION_FIFO', 'STOCK_HISTORIQUE',
    'BON_SORTIE_CREATE', 'BON_SORTIE_VALIDATE', 'BON_SORTIE_CANCEL', 'BON_SORTIE_READ'
);

-- CHEF_ATELIER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.name = 'CHEF_ATELIER' 
AND p.name IN (
    'PRODUIT_READ',
    'STOCK_READ', 'STOCK_HISTORIQUE',
    'BON_SORTIE_CREATE', 'BON_SORTIE_READ'
);
```

---

## 📌 Résumé des Étapes d'Implémentation

1. ✅ Ajouter les dépendances Spring Security et JWT dans `pom.xml`
2. ✅ Créer les enums `RoleName` et `PermissionName`
3. ✅ Créer les entités: `UserApp`, `RoleApp`, `Permission`, `UserPermission`, `RefreshToken`, `AuditLog`
4. ✅ Créer les repositories correspondants
5. ✅ Implémenter `JwtService` et `JwtAuthenticationFilter`
6. ✅ Configurer `SecurityConfig`
7. ✅ Implémenter `AuthService` (login, register, refresh token)
8. ✅ Ajouter `@PreAuthorize` sur tous les endpoints existants
9. ✅ Implémenter le service de gestion des permissions dynamiques
10. ✅ Créer le système d'audit
11. ✅ Écrire les tests unitaires
12. ✅ Créer `Dockerfile` et `docker-compose.yml`
13. ✅ Configurer GitHub Actions pour CI/CD

---

**Document créé le: 01/01/2026**  
**Version: 1.0**  
**Application: Tricol Supplier Chain**

