# 📚 Complete Guide: Permissions, Exceptions, Authorization & Roles

## 📋 Table of Contents
1. [Permissions System](#permissions-system)
2. [Exception Handling](#exception-handling)
3. [Authorization & Roles](#authorization--roles)
4. [Practical Examples](#practical-examples)

---

## 🔐 Permissions System

### How Permissions Work

```
User Login
    ↓
Load UserApp from Database
    ↓
Get Role (e.g., ADMIN)
    ↓
Get Permissions from Role
    ↓
Add Custom Permissions (if any)
    ↓
Build Authorities List
    ↓
Set in SecurityContext
```

### Permission Levels

```
┌─────────────────────────────────────┐
│ 1. Role-Based Permissions           │
│    (Assigned to all users with role)│
└─────────────────────────────────────┘
           ↓
┌─────────────────────────────────────┐
│ 2. Custom User Permissions          │
│    (Override role permissions)      │
└─────────────────────────────────────┘
```

### Available Permissions

```java
// Supplier Permissions
FOURNISSEUR_CREATE      // Create supplier
FOURNISSEUR_UPDATE      // Update supplier
FOURNISSEUR_DELETE      // Delete supplier
FOURNISSEUR_READ        // View suppliers

// Product Permissions
PRODUIT_CREATE          // Create product
PRODUIT_UPDATE          // Update product
PRODUIT_DELETE          // Delete product
PRODUIT_READ            // View products
PRODUIT_CONFIGURE_SEUIL // Configure alert thresholds

// Order Permissions
COMMANDE_CREATE         // Create order
COMMANDE_UPDATE         // Update order
COMMANDE_VALIDATE       // Validate order
COMMANDE_CANCEL         // Cancel order
COMMANDE_RECEIVE        // Receive order
COMMANDE_READ           // View orders

// Stock Permissions
STOCK_READ              // View stock
STOCK_VALORISATION_FIFO // View FIFO valuation
STOCK_HISTORIQUE        // View stock history

// Delivery Note Permissions
BON_SORTIE_CREATE       // Create delivery note
BON_SORTIE_VALIDATE     // Validate delivery note
BON_SORTIE_CANCEL       // Cancel delivery note
BON_SORTIE_READ         // View delivery notes

// Admin Permissions
USER_MANAGE             // Manage users
AUDIT_VIEW              // View audit logs
```

### How to Apply Permissions

#### 1. Method-Level Security (@PreAuthorize)

```java
@RestController
@RequestMapping("/api/v1/produits")
public class ProduitController {

    // Only users with PRODUIT_READ permission
    @GetMapping
    @PreAuthorize("hasAuthority('PRODUIT_READ')")
    public ResponseEntity<List<ProduitResponseDTO>> getAllProduits() {
        return ResponseEntity.ok(produitService.getAllProduits());
    }

    // Only users with PRODUIT_CREATE permission
    @PostMapping
    @PreAuthorize("hasAuthority('PRODUIT_CREATE')")
    public ResponseEntity<ProduitResponseDTO> createProduit(
            @Valid @RequestBody ProduitRequestDTO request) {
        return ResponseEntity.ok(produitService.createProduit(request));
    }

    // Only users with PRODUIT_UPDATE permission
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUIT_UPDATE')")
    public ResponseEntity<ProduitResponseDTO> updateProduit(
            @PathVariable Long id,
            @Valid @RequestBody ProduitUpdatDTO request) {
        return ResponseEntity.ok(produitService.updateProduit(id, request));
    }

    // Only users with PRODUIT_DELETE permission
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUIT_DELETE')")
    public ResponseEntity<Void> deleteProduit(@PathVariable Long id) {
        produitService.deleteProduit(id);
        return ResponseEntity.ok().build();
    }
}
```

#### 2. Role-Based Security (@PreAuthorize with hasRole)

```java
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    // Only ADMIN role
    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponseDTO>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    // ADMIN or RESPONSABLE_ACHATS
    @GetMapping("/reports")
    @PreAuthorize("hasRole('ADMIN') or hasRole('RESPONSABLE_ACHATS')")
    public ResponseEntity<ReportDTO> getReports() {
        return ResponseEntity.ok(reportService.generateReport());
    }
}
```

#### 3. Multiple Permissions (AND/OR)

```java
@PostMapping("/validate")
@PreAuthorize("hasAuthority('COMMANDE_VALIDATE') and hasAuthority('COMMANDE_READ')")
public ResponseEntity<CommandeDTO> validateCommande(@PathVariable Long id) {
    return ResponseEntity.ok(commandeService.validate(id));
}

@PostMapping("/approve")
@PreAuthorize("hasAuthority('COMMANDE_VALIDATE') or hasRole('ADMIN')")
public ResponseEntity<CommandeDTO> approveCommande(@PathVariable Long id) {
    return ResponseEntity.ok(commandeService.approve(id));
}
```

#### 4. Custom Permission Checker

```java
@Service
public class PermissionService {

    public boolean hasPermission(UserApp user, String permissionName) {
        return user.getAuthorities().stream()
                .anyMatch(auth -> auth.getAuthority().equals(permissionName));
    }

    public boolean hasAnyPermission(UserApp user, String... permissions) {
        return user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(auth -> Arrays.asList(permissions).contains(auth));
    }
}

// Usage in service
@Service
public class ProduitServiceImpl {

    @Autowired
    private PermissionService permissionService;

    public void createProduit(ProduitRequestDTO request, UserApp user) {
        if (!permissionService.hasPermission(user, "PRODUIT_CREATE")) {
            throw new OperationNotAllowedException("Permission denied");
        }
        // Create product
    }
}
```

---

## ⚠️ Exception Handling

### Exception Hierarchy

```
Exception
    ├── BusinessException (Custom)
    │   ├── ResourceNotFoundException
    │   ├── DuplicateResourceException
    │   ├── StockInsuffisantException
    │   └── OperationNotAllowedException
    │
    └── Spring Security Exceptions
        ├── AuthenticationException
        └── AccessDeniedException
```

### Custom Exceptions

```java
// Base exception
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}

// Resource not found
public class ResourceNotFoundException extends BusinessException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}

// Duplicate resource
public class DuplicateResourceException extends BusinessException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}

// Insufficient stock
public class StockInsuffisantException extends BusinessException {
    public StockInsuffisantException(String message) {
        super(message);
    }
}

// Operation not allowed
public class OperationNotAllowedException extends BusinessException {
    public OperationNotAllowedException(String message) {
        super(message);
    }
}
```

### How to Throw Exceptions

```java
@Service
public class ProduitServiceImpl {

    public ProduitResponseDTO getProduit(Long id) {
        return produitRepository.findById(id)
                .map(produitMapper::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException(
                    "Produit avec ID " + id + " non trouvé"
                ));
    }

    public ProduitResponseDTO createProduit(ProduitRequestDTO request) {
        if (produitRepository.existsByReference(request.getReference())) {
            throw new DuplicateResourceException(
                "Un produit avec cette référence existe déjà"
            );
        }
        // Create product
    }

    public void reserveStock(Long produitId, Double quantity) {
        Produit produit = produitRepository.findById(produitId)
                .orElseThrow(() -> new ResourceNotFoundException("Produit non trouvé"));

        if (produit.getStockActuel() < quantity) {
            throw new StockInsuffisantException(
                "Stock insuffisant. Disponible: " + produit.getStockActuel()
            );
        }
        // Reserve stock
    }
}
```

---

## 🛡️ Exception Handling: Filters vs Global Handler

### 1. Filter-Level Exception Handling

**Where**: `JwtAuthenticationFilter`
**When**: During authentication (JWT validation)
**Scope**: Only authentication-related errors

```java
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        try {
            final String authHeader = request.getHeader("Authorization");
            
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                filterChain.doFilter(request, response);
                return;
            }

            final String jwt = authHeader.substring(7);
            final String username = jwtService.extractUsername(jwt);

            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                if (jwtService.isTokenValid(jwt, userDetails)) {
                    UsernamePasswordAuthenticationToken authToken = 
                        new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities()
                        );
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
            filterChain.doFilter(request, response);

        } catch (ExpiredJwtException e) {
            // Handle expired token
            response.setStatus(401);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Token expiré\",\"status\":401}");
        } catch (MalformedJwtException e) {
            // Handle malformed token
            response.setStatus(401);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Token invalide\",\"status\":401}");
        } catch (Exception e) {
            // Handle other errors
            response.setStatus(401);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Erreur d'authentification\",\"status\":401}");
        }
    }
}
```

**Advantages**:
- ✅ Catches authentication errors early
- ✅ Prevents request from reaching controller
- ✅ Fast response

**Disadvantages**:
- ❌ Limited to authentication only
- ❌ Can't access business logic
- ❌ Harder to test

### 2. Global Exception Handler

**Where**: `GlobalHandler` (ControllerAdvice)
**When**: During request processing (business logic)
**Scope**: All exceptions in controllers and services

```java
@RestControllerAdvice
@Slf4j
public class GlobalHandler {

    // Handle custom business exceptions
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(
            ResourceNotFoundException ex,
            HttpServletRequest request) {
        
        ErrorResponse error = ErrorResponse.builder()
                .error("NOT_FOUND")
                .message(ex.getMessage())
                .status(404)
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(404).body(error);
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateResource(
            DuplicateResourceException ex,
            HttpServletRequest request) {
        
        ErrorResponse error = ErrorResponse.builder()
                .error("DUPLICATE_RESOURCE")
                .message(ex.getMessage())
                .status(409)
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(409).body(error);
    }

    @ExceptionHandler(StockInsuffisantException.class)
    public ResponseEntity<ErrorResponse> handleStockInsuffisant(
            StockInsuffisantException ex,
            HttpServletRequest request) {
        
        ErrorResponse error = ErrorResponse.builder()
                .error("INSUFFICIENT_STOCK")
                .message(ex.getMessage())
                .status(400)
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(400).body(error);
    }

    @ExceptionHandler(OperationNotAllowedException.class)
    public ResponseEntity<ErrorResponse> handleOperationNotAllowed(
            OperationNotAllowedException ex,
            HttpServletRequest request) {
        
        ErrorResponse error = ErrorResponse.builder()
                .error("OPERATION_NOT_ALLOWED")
                .message(ex.getMessage())
                .status(403)
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(403).body(error);
    }

    // Handle validation errors
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationError(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));

        ErrorResponse error = ErrorResponse.builder()
                .error("VALIDATION_ERROR")
                .message(message)
                .status(400)
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(400).body(error);
    }

    // Handle generic exceptions
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex,
            HttpServletRequest request) {
        
        log.error("Unexpected error", ex);

        ErrorResponse error = ErrorResponse.builder()
                .error("INTERNAL_SERVER_ERROR")
                .message("Une erreur interne s'est produite")
                .status(500)
                .timestamp(LocalDateTime.now())
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(500).body(error);
    }
}
```

### Difference: Filter vs Global Handler

| Aspect | Filter | Global Handler |
|--------|--------|-----------------|
| **When** | Before controller | In controller/service |
| **Scope** | Authentication only | All business logic |
| **Access** | Request/Response only | Full exception details |
| **Performance** | Faster (early exit) | Slower (full processing) |
| **Use Case** | JWT validation | Business exceptions |
| **Example** | Expired token | Product not found |

```
Request Flow:
    ↓
[Filter] ← Catches auth errors here
    ↓
[Controller]
    ↓
[Service] ← Catches business errors here
    ↓
[Global Handler] ← Formats response
    ↓
Response
```

---

## 👥 Authorization & Roles

### Role Hierarchy

```
ADMIN (Full Access)
    ├── All permissions
    └── Can manage users

RESPONSABLE_ACHATS (Purchase Manager)
    ├── Supplier management
    ├── Product management
    ├── Order management
    └── Stock viewing

MAGASINIER (Warehouse Manager)
    ├── Order reception
    ├── Stock management
    ├── Delivery notes
    └── Supplier/Product viewing

CHEF_ATELIER (Workshop Supervisor)
    ├── Product viewing
    ├── Stock viewing
    └── Delivery note creation
```

### How Authorization Works

```java
// 1. User entity with role
@Entity
public class UserApp implements UserDetails {
    @ManyToOne
    private RoleApp role;  // e.g., ADMIN, MAGASINIER
    
    @OneToMany
    private Set<UserPermission> customPermissions;
}

// 2. Role with permissions
@Entity
public class RoleApp {
    @Enumerated(EnumType.STRING)
    private RoleName name;  // ADMIN, RESPONSABLE_ACHATS, etc.
    
    @ManyToMany
    private Set<Permission> permissions;
}

// 3. Permission
@Entity
public class Permission {
    @Enumerated(EnumType.STRING)
    private PermissionName name;  // PRODUIT_CREATE, PRODUIT_READ, etc.
}

// 4. Build authorities
@Override
public Collection<? extends GrantedAuthority> getAuthorities() {
    Set<GrantedAuthority> authorities = new HashSet<>();
    
    // Add role
    if (role != null) {
        authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getName()));
        
        // Add role permissions
        role.getPermissions().forEach(permission ->
            authorities.add(new SimpleGrantedAuthority(permission.getName()))
        );
    }
    
    // Add custom permissions
    customPermissions.forEach(up -> {
        if (up.isGranted()) {
            authorities.add(new SimpleGrantedAuthority(up.getPermission().getName()));
        }
    });
    
    return authorities;
}
```

### Using Authorization in Code

```java
@RestController
@RequestMapping("/api/v1/produits")
public class ProduitController {

    @Autowired
    private ProduitService produitService;

    // Check permission
    @GetMapping
    @PreAuthorize("hasAuthority('PRODUIT_READ')")
    public ResponseEntity<List<ProduitResponseDTO>> list() {
        return ResponseEntity.ok(produitService.getAllProduits());
    }

    // Check role
    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('RESPONSABLE_ACHATS')")
    public ResponseEntity<ProduitResponseDTO> create(
            @Valid @RequestBody ProduitRequestDTO request) {
        return ResponseEntity.ok(produitService.createProduit(request));
    }

    // Check multiple permissions
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUIT_UPDATE') and hasAuthority('PRODUIT_READ')")
    public ResponseEntity<ProduitResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody ProduitUpdatDTO request) {
        return ResponseEntity.ok(produitService.updateProduit(id, request));
    }

    // Get current user
    @GetMapping("/my-permissions")
    public ResponseEntity<List<String>> getMyPermissions(
            @AuthenticationPrincipal UserApp user) {
        List<String> permissions = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());
        return ResponseEntity.ok(permissions);
    }
}
```

---

## 💡 Practical Examples

### Example 1: Create Product (with permission check)

```java
@PostMapping
@PreAuthorize("hasAuthority('PRODUIT_CREATE')")
public ResponseEntity<ProduitResponseDTO> createProduit(
        @Valid @RequestBody ProduitRequestDTO request,
        @AuthenticationPrincipal UserApp user) {
    
    try {
        // Check permission (redundant but explicit)
        if (!user.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("PRODUIT_CREATE"))) {
            throw new OperationNotAllowedException("Permission denied");
        }

        // Create product
        ProduitResponseDTO response = produitService.createProduit(request);
        
        // Log action
        auditLogService.log(user, "CREATE_PRODUCT", "Product: " + response.getId());
        
        return ResponseEntity.status(201).body(response);
        
    } catch (DuplicateResourceException e) {
        // Handled by GlobalHandler
        throw e;
    } catch (Exception e) {
        // Handled by GlobalHandler
        throw new BusinessException("Error creating product: " + e.getMessage());
    }
}
```

### Example 2: Receive Order (with role check)

```java
@PostMapping("/{id}/receive")
@PreAuthorize("hasRole('MAGASINIER') or hasRole('ADMIN')")
public ResponseEntity<CommandeResponseDTO> receiveOrder(
        @PathVariable Long id,
        @AuthenticationPrincipal UserApp user) {
    
    try {
        CommandeFournisseur commande = commandeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        if (!commande.getStatut().equals(StatutCommande.VALIDEE)) {
            throw new OperationNotAllowedException(
                "Only validated orders can be received"
            );
        }

        // Receive order
        CommandeResponseDTO response = commandeService.receiveOrder(id);
        
        // Log action
        auditLogService.log(user, "RECEIVE_ORDER", "Order: " + id);
        
        return ResponseEntity.ok(response);
        
    } catch (ResourceNotFoundException | OperationNotAllowedException e) {
        throw e;
    }
}
```

### Example 3: Delete Supplier (admin only)

```java
@DeleteMapping("/{id}")
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<Void> deleteSupplier(
        @PathVariable Long id,
        @AuthenticationPrincipal UserApp user) {
    
    try {
        Fournisseur fournisseur = fournisseurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));

        // Check if supplier has active orders
        if (commandeRepository.existsByFournisseurAndStatutNot(
                fournisseur, StatutCommande.ANNULEE)) {
            throw new OperationNotAllowedException(
                "Cannot delete supplier with active orders"
            );
        }

        fournisseurService.deleteSupplier(id);
        
        // Log action
        auditLogService.log(user, "DELETE_SUPPLIER", "Supplier: " + id);
        
        return ResponseEntity.ok().build();
        
    } catch (ResourceNotFoundException | OperationNotAllowedException e) {
        throw e;
    }
}
```

---

## 🎯 Summary

### Permissions
- ✅ Applied via `@PreAuthorize("hasAuthority('...')")`
- ✅ Stored in database (permissions table)
- ✅ Assigned to roles
- ✅ Can be overridden per user

### Exceptions
- ✅ **Filter Level**: JWT validation errors (401)
- ✅ **Global Handler**: Business logic errors (400, 404, 409, 500)
- ✅ Custom exceptions for specific cases
- ✅ Consistent error response format

### Authorization
- ✅ Role-based: `@PreAuthorize("hasRole('ADMIN')")`
- ✅ Permission-based: `@PreAuthorize("hasAuthority('PRODUIT_CREATE')")`
- ✅ Combined: `@PreAuthorize("hasRole('ADMIN') or hasAuthority('...')")`
- ✅ Access current user: `@AuthenticationPrincipal UserApp user`

### Roles
- ✅ ADMIN: Full access
- ✅ RESPONSABLE_ACHATS: Purchase management
- ✅ MAGASINIER: Warehouse management
- ✅ CHEF_ATELIER: Workshop supervision
