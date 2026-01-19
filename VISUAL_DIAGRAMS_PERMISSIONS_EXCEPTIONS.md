# 📊 Visual Diagrams: Permissions, Exceptions & Authorization

## 🔐 Permission Flow

```
┌─────────────────────────────────────────────────────────────┐
│                    User Login                               │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│              Load UserApp from Database                     │
│  - username, email, password, role_id                       │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│              Get Role (e.g., ADMIN)                         │
│  - role_id → roles table                                    │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│         Get Permissions from Role                           │
│  - role_id → role_permissions → permissions table           │
│  - Result: [PRODUIT_CREATE, PRODUIT_READ, ...]             │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│      Add Custom User Permissions (if any)                   │
│  - user_id → user_permissions table                         │
│  - Override role permissions                               │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│         Build Authorities List                              │
│  - ROLE_ADMIN                                               │
│  - PRODUIT_CREATE                                           │
│  - PRODUIT_READ                                             │
│  - COMMANDE_VALIDATE                                        │
│  - ...                                                      │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│      Set in SecurityContext                                 │
│  - Available for @PreAuthorize checks                       │
└─────────────────────────────────────────────────────────────┘
```

---

## ⚠️ Exception Handling Flow

### Complete Request Flow

```
┌──────────────────────────────────────────────────────────────┐
│                    HTTP Request                              │
│              GET /api/v1/produits                            │
│              Header: Authorization: Bearer <jwt>            │
└──────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────┐
│          JwtAuthenticationFilter                             │
│  ┌────────────────────────────────────────────────────────┐ │
│  │ 1. Extract JWT from header                            │ │
│  │ 2. Validate JWT signature                             │ │
│  │ 3. Check expiration                                   │ │
│  │ 4. Load user from database                            │ │
│  │ 5. Set SecurityContext                                │ │
│  └────────────────────────────────────────────────────────┘ │
│                                                              │
│  Exceptions caught here:                                    │
│  ├─ ExpiredJwtException → 401                              │
│  ├─ MalformedJwtException → 401                            │
│  ├─ SignatureException → 401                               │
│  └─ Other → 401                                            │
└──────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────┐
│          SecurityFilterChain                                 │
│  ┌────────────────────────────────────────────────────────┐ │
│  │ Check @PreAuthorize annotation                        │ │
│  │ - hasAuthority('PRODUIT_READ')?                       │ │
│  │ - hasRole('ADMIN')?                                   │ │
│  └────────────────────────────────────────────────────────┘ │
│                                                              │
│  If denied:                                                 │
│  └─ AccessDeniedException → 403                            │
└──────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────┐
│          Controller Method                                   │
│  @GetMapping                                                │
│  @PreAuthorize("hasAuthority('PRODUIT_READ')")             │
│  public ResponseEntity<List<ProduitResponseDTO>> list() {  │
│      return ResponseEntity.ok(service.list());             │
│  }                                                          │
└──────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────┐
│          Service Layer                                       │
│  ┌────────────────────────────────────────────────────────┐ │
│  │ Business Logic                                        │ │
│  │ - Validate input                                      │ │
│  │ - Check business rules                               │ │
│  │ - Access database                                    │ │
│  └────────────────────────────────────────────────────────┘ │
│                                                              │
│  Exceptions thrown here:                                    │
│  ├─ ResourceNotFoundException → 404                        │
│  ├─ DuplicateResourceException → 409                       │
│  ├─ StockInsuffisantException → 400                        │
│  └─ OperationNotAllowedException → 403                     │
└──────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────┐
│          GlobalHandler (@RestControllerAdvice)              │
│  ┌────────────────────────────────────────────────────────┐ │
│  │ @ExceptionHandler(ResourceNotFoundException.class)    │ │
│  │ → Format error response                               │ │
│  │ → Set status 404                                      │ │
│  │ → Return JSON error                                   │ │
│  └────────────────────────────────────────────────────────┘ │
└──────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────┐
│                    HTTP Response                             │
│              Status: 404                                     │
│              Body: {                                         │
│                "error": "NOT_FOUND",                         │
│                "message": "Product not found",               │
│                "status": 404,                                │
│                "timestamp": "2024-01-15T10:30:00"           │
│              }                                               │
└──────────────────────────────────────────────────────────────┘
```

---

## 🛡️ Filter vs Global Handler

### Filter-Level Exception Handling

```
Request
  ↓
┌─────────────────────────────────────┐
│  JwtAuthenticationFilter            │
│  ┌───────────────────────────────┐  │
│  │ try {                         │  │
│  │   Extract JWT                │  │
│  │   Validate JWT               │  │
│  │   Load user                  │  │
│  │ } catch (ExpiredJwtException)│  │
│  │   response.setStatus(401)    │  │
│  │   response.write(error JSON) │  │
│  │   return (don't continue)    │  │
│  │ }                             │  │
│  └───────────────────────────────┘  │
└─────────────────────────────────────┘
  ↓
Response (401) ← Stops here, doesn't reach controller
```

### Global Handler Exception Handling

```
Request
  ↓
Controller
  ↓
Service
  ↓
throw ResourceNotFoundException("Not found")
  ↓
┌─────────────────────────────────────┐
│  GlobalHandler                      │
│  ┌───────────────────────────────┐  │
│  │ @ExceptionHandler(            │  │
│  │   ResourceNotFoundException   │  │
│  │ )                             │  │
│  │ public ResponseEntity<...>    │  │
│  │   error.setStatus(404)        │  │
│  │   return ResponseEntity(error)│  │
│  │ }                             │  │
│  └───────────────────────────────┘  │
└─────────────────────────────────────┘
  ↓
Response (404)
```

### Comparison Table

```
┌─────────────────────┬──────────────────┬──────────────────┐
│ Aspect              │ Filter           │ Global Handler   │
├─────────────────────┼──────────────────┼──────────────────┤
│ When                │ Before request   │ During request   │
│ Scope               │ Auth only        │ All exceptions   │
│ Access              │ Request/Response │ Full exception   │
│ Performance         │ Faster           │ Slower           │
│ Use Case            │ JWT validation   │ Business logic   │
│ Example             │ Expired token    │ Product not found│
│ Status Code         │ 401              │ 400-500          │
└─────────────────────┴──────────────────┴──────────────────┘
```

---

## 👥 Authorization Flow

### Role-Based Authorization

```
Request with JWT
  ↓
Extract user from token
  ↓
┌──────────────────────────────────────┐
│ Check @PreAuthorize("hasRole(...)")  │
│                                      │
│ User role: ADMIN                     │
│ Required: hasRole('ADMIN')           │
│                                      │
│ ADMIN == ADMIN? YES ✓                │
└──────────────────────────────────────┘
  ↓
Continue to controller
```

### Permission-Based Authorization

```
Request with JWT
  ↓
Extract user from token
  ↓
Load user authorities:
  - ROLE_ADMIN
  - PRODUIT_CREATE
  - PRODUIT_READ
  - PRODUIT_UPDATE
  - COMMANDE_VALIDATE
  ↓
┌──────────────────────────────────────┐
│ Check @PreAuthorize(                 │
│   "hasAuthority('PRODUIT_CREATE')"   │
│ )                                    │
│                                      │
│ User authorities: [...]              │
│ Required: PRODUIT_CREATE             │
│                                      │
│ Found? YES ✓                         │
└──────────────────────────────────────┘
  ↓
Continue to controller
```

### Complex Authorization

```
Request with JWT
  ↓
Extract user from token
  ↓
┌──────────────────────────────────────────────────────────┐
│ Check @PreAuthorize(                                     │
│   "hasRole('ADMIN') or hasAuthority('PRODUIT_CREATE')"  │
│ )                                                        │
│                                                          │
│ User role: RESPONSABLE_ACHATS                           │
│ User authorities: [PRODUIT_CREATE, PRODUIT_READ, ...]   │
│                                                          │
│ hasRole('ADMIN')? NO                                    │
│ hasAuthority('PRODUIT_CREATE')? YES ✓                   │
│                                                          │
│ Result: YES (OR condition) ✓                            │
└──────────────────────────────────────────────────────────┘
  ↓
Continue to controller
```

---

## 📊 Permission Hierarchy

```
┌─────────────────────────────────────────────────────────┐
│                    ADMIN                                │
│  ┌───────────────────────────────────────────────────┐  │
│  │ All Permissions                                   │  │
│  │ - FOURNISSEUR_*                                   │  │
│  │ - PRODUIT_*                                       │  │
│  │ - COMMANDE_*                                      │  │
│  │ - STOCK_*                                         │  │
│  │ - BON_SORTIE_*                                    │  │
│  │ - USER_MANAGE                                     │  │
│  │ - AUDIT_VIEW                                      │  │
│  └───────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────┘
                              ↓
        ┌─────────────────────┼─────────────────────┐
        ↓                     ↓                     ↓
┌──────────────────┐ ┌──────────────────┐ ┌──────────────────┐
│ RESPONSABLE_     │ │   MAGASINIER     │ │  CHEF_ATELIER    │
│ ACHATS           │ │                  │ │                  │
├──────────────────┤ ├──────────────────┤ ├──────────────────┤
│ FOURNISSEUR_*    │ │ FOURNISSEUR_READ │ │ PRODUIT_READ     │
│ PRODUIT_*        │ │ PRODUIT_READ     │ │ STOCK_READ       │
│ COMMANDE_*       │ │ COMMANDE_RECEIVE │ │ STOCK_HISTORIQUE │
│ STOCK_*          │ │ STOCK_*          │ │ BON_SORTIE_*     │
│ BON_SORTIE_READ  │ │ BON_SORTIE_*     │ │                  │
└──────────────────┘ └──────────────────┘ └──────────────────┘
```

---

## 🔄 Exception Handling Decision Tree

```
Exception thrown
  ↓
┌─────────────────────────────────────┐
│ Is it in a Filter?                  │
├─────────────────────────────────────┤
│ YES → Handle in Filter              │
│       - ExpiredJwtException         │
│       - MalformedJwtException       │
│       - SignatureException          │
│       - Return 401                  │
│                                     │
│ NO → Continue                       │
└─────────────────────────────────────┘
  ↓
┌─────────────────────────────────────┐
│ Is it a Business Exception?         │
├─────────────────────────────────────┤
│ YES → Throw to GlobalHandler        │
│       - ResourceNotFoundException   │
│       - DuplicateResourceException  │
│       - StockInsuffisantException   │
│       - OperationNotAllowedException│
│       - Return 400-409              │
│                                     │
│ NO → Continue                       │
└─────────────────────────────────────┘
  ↓
┌─────────────────────────────────────┐
│ Is it a Validation Error?           │
├─────────────────────────────────────┤
│ YES → GlobalHandler catches         │
│       - MethodArgumentNotValidEx    │
│       - Return 400                  │
│                                     │
│ NO → Continue                       │
└─────────────────────────────────────┘
  ↓
┌─────────────────────────────────────┐
│ Generic Exception                   │
├─────────────────────────────────────┤
│ GlobalHandler catches               │
│ - Return 500                        │
└─────────────────────────────────────┘
```

---

## 💡 Request Processing with All Layers

```
┌─────────────────────────────────────────────────────────────┐
│ 1. HTTP Request arrives                                     │
│    GET /api/v1/produits/1                                   │
│    Header: Authorization: Bearer eyJhbGc...                 │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│ 2. JwtAuthenticationFilter                                  │
│    ├─ Extract JWT                                           │
│    ├─ Validate signature                                    │
│    ├─ Check expiration                                      │
│    ├─ Load UserApp                                          │
│    ├─ Build authorities                                     │
│    └─ Set SecurityContext                                   │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│ 3. SecurityFilterChain                                      │
│    ├─ Check @PreAuthorize("hasAuthority('PRODUIT_READ')")  │
│    ├─ User has PRODUIT_READ? YES                           │
│    └─ Continue                                              │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│ 4. ProduitController                                        │
│    @GetMapping("/{id}")                                     │
│    @PreAuthorize("hasAuthority('PRODUIT_READ')")           │
│    public ResponseEntity<ProduitResponseDTO> get(          │
│        @PathVariable Long id) {                            │
│        return ResponseEntity.ok(service.get(id));          │
│    }                                                        │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│ 5. ProduitService                                           │
│    public ProduitResponseDTO get(Long id) {                │
│        return produitRepository.findById(id)               │
│            .map(produitMapper::toDTO)                      │
│            .orElseThrow(() ->                              │
│                new ResourceNotFoundException(...)          │
│            );                                              │
│    }                                                        │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│ 6. GlobalHandler (if exception)                             │
│    @ExceptionHandler(ResourceNotFoundException.class)       │
│    public ResponseEntity<ErrorResponse> handle(...) {       │
│        return ResponseEntity.status(404).body(error);       │
│    }                                                        │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│ 7. HTTP Response                                            │
│    Status: 200 OK or 404 Not Found                          │
│    Body: JSON response                                      │
└─────────────────────────────────────────────────────────────┘
```

---

## 🎯 Summary

- **Permissions**: Stored in DB, assigned to roles, checked via @PreAuthorize
- **Exceptions**: Filter for auth (401), GlobalHandler for business (400-500)
- **Authorization**: Role-based or permission-based checks
- **Roles**: ADMIN > RESPONSABLE_ACHATS > MAGASINIER > CHEF_ATELIER
