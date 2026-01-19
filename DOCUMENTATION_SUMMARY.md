# 📚 Documentation Summary

## 📖 Complete Documentation Created

### 1. **PERMISSIONS_EXCEPTIONS_AUTHORIZATION_GUIDE.md** (Main Guide)
   - ✅ Complete permissions system explanation
   - ✅ How to apply permissions (@PreAuthorize)
   - ✅ Exception handling (Filter vs Global)
   - ✅ Authorization & roles
   - ✅ Practical examples
   - ✅ Custom permission checker

### 2. **QUICK_REFERENCE_PERMISSIONS_AUTHORIZATION.md** (Quick Ref)
   - ✅ Permission annotations
   - ✅ Exception quick reference
   - ✅ Authorization patterns
   - ✅ Role permissions matrix
   - ✅ Code examples
   - ✅ Best practices

### 3. **VISUAL_DIAGRAMS_PERMISSIONS_EXCEPTIONS.md** (Diagrams)
   - ✅ Permission flow diagram
   - ✅ Exception handling flow
   - ✅ Filter vs Global handler comparison
   - ✅ Authorization flow
   - ✅ Permission hierarchy
   - ✅ Complete request processing

---

## 🎯 Key Concepts

### Permissions
```
What: Fine-grained access control
Where: Database (permissions table)
How: @PreAuthorize("hasAuthority('PERMISSION_NAME')")
Example: @PreAuthorize("hasAuthority('PRODUIT_CREATE')")
```

### Exceptions
```
Filter Level:
  - When: JWT validation
  - Status: 401
  - Examples: ExpiredJwtException, MalformedJwtException

Global Handler:
  - When: Business logic
  - Status: 400-500
  - Examples: ResourceNotFoundException, DuplicateResourceException
```

### Authorization
```
Role-Based:
  @PreAuthorize("hasRole('ADMIN')")

Permission-Based:
  @PreAuthorize("hasAuthority('PRODUIT_CREATE')")

Combined:
  @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUIT_CREATE')")
```

### Roles
```
ADMIN → All permissions
RESPONSABLE_ACHATS → Purchase management
MAGASINIER → Warehouse management
CHEF_ATELIER → Workshop supervision
```

---

## 📋 Permission List

### Supplier (Fournisseur)
- FOURNISSEUR_CREATE
- FOURNISSEUR_UPDATE
- FOURNISSEUR_DELETE
- FOURNISSEUR_READ

### Product (Produit)
- PRODUIT_CREATE
- PRODUIT_UPDATE
- PRODUIT_DELETE
- PRODUIT_READ
- PRODUIT_CONFIGURE_SEUIL

### Order (Commande)
- COMMANDE_CREATE
- COMMANDE_UPDATE
- COMMANDE_VALIDATE
- COMMANDE_CANCEL
- COMMANDE_RECEIVE
- COMMANDE_READ

### Stock
- STOCK_READ
- STOCK_VALORISATION_FIFO
- STOCK_HISTORIQUE

### Delivery Note (Bon Sortie)
- BON_SORTIE_CREATE
- BON_SORTIE_VALIDATE
- BON_SORTIE_CANCEL
- BON_SORTIE_READ

### Admin
- USER_MANAGE
- AUDIT_VIEW

---

## 🔐 How to Apply Permissions

### Step 1: Add @PreAuthorize to Controller
```java
@PostMapping
@PreAuthorize("hasAuthority('PRODUIT_CREATE')")
public ResponseEntity<ProduitResponseDTO> create(...) {
    return ResponseEntity.ok(service.create(...));
}
```

### Step 2: Assign Permission to Role
```sql
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'RESPONSABLE_ACHATS'
AND p.name = 'PRODUIT_CREATE';
```

### Step 3: Assign Role to User
```sql
UPDATE users SET role_id = 2 WHERE id = 1;
```

### Step 4: Test
```bash
curl -X POST http://localhost:8089/api/v1/produits \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"nom":"Product","reference":"REF001",...}'
```

---

## ⚠️ Exception Handling

### Filter-Level (Authentication)
```java
// In JwtAuthenticationFilter
try {
    // JWT validation
} catch (ExpiredJwtException e) {
    response.setStatus(401);
    response.getWriter().write("{\"error\":\"Token expired\"}");
}
```

### Global Handler (Business Logic)
```java
// In GlobalHandler
@ExceptionHandler(ResourceNotFoundException.class)
public ResponseEntity<ErrorResponse> handle(
        ResourceNotFoundException ex) {
    return ResponseEntity.status(404)
            .body(new ErrorResponse("NOT_FOUND", ex.getMessage()));
}
```

### Difference
| Aspect | Filter | Global Handler |
|--------|--------|-----------------|
| When | Before controller | In controller/service |
| Scope | Auth only | All exceptions |
| Status | 401 | 400-500 |
| Example | Expired JWT | Product not found |

---

## 👥 Authorization Examples

### Example 1: Permission Check
```java
@GetMapping
@PreAuthorize("hasAuthority('PRODUIT_READ')")
public ResponseEntity<List<ProduitResponseDTO>> list() {
    return ResponseEntity.ok(service.list());
}
```

### Example 2: Role Check
```java
@PostMapping
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<UserResponseDTO> createUser(...) {
    return ResponseEntity.ok(service.create(...));
}
```

### Example 3: Multiple Conditions
```java
@PutMapping("/{id}")
@PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUIT_UPDATE')")
public ResponseEntity<ProduitResponseDTO> update(...) {
    return ResponseEntity.ok(service.update(...));
}
```

### Example 4: Get Current User
```java
@GetMapping("/profile")
public ResponseEntity<UserResponseDTO> getProfile(
        @AuthenticationPrincipal UserApp user) {
    return ResponseEntity.ok(mapper.toDTO(user));
}
```

---

## 🎯 Best Practices

### ✅ DO
1. Use @PreAuthorize for declarative security
2. Throw specific exceptions (not generic)
3. Log security events
4. Use @AuthenticationPrincipal for current user
5. Check permissions at method level
6. Use GlobalHandler for business exceptions
7. Use Filter for authentication exceptions

### ❌ DON'T
1. Check permissions manually in code
2. Throw generic exceptions
3. Expose sensitive info in error messages
4. Hardcode permissions
5. Mix authentication and business logic
6. Catch all exceptions with generic handler
7. Ignore security exceptions

---

## 📞 Common Issues & Solutions

### Issue 1: 403 Forbidden
**Cause**: User doesn't have required permission
**Solution**: 
- Check @PreAuthorize annotation
- Verify user has permission in database
- Check role permissions mapping

### Issue 2: 401 Unauthorized
**Cause**: Invalid or expired JWT
**Solution**:
- Get new token from /api/v1/auth/login
- Check token format: "Bearer <token>"
- Verify JWT secret is correct

### Issue 3: Exception not caught
**Cause**: Exception thrown in filter
**Solution**:
- Use GlobalHandler for business logic
- Use Filter for authentication only
- Check exception type

### Issue 4: Permission not applied
**Cause**: @PreAuthorize not on method
**Solution**:
- Add @PreAuthorize annotation
- Check annotation syntax
- Verify permission name

---

## 🔗 Related Files

### Documentation
- `PERMISSIONS_EXCEPTIONS_AUTHORIZATION_GUIDE.md` - Full guide
- `QUICK_REFERENCE_PERMISSIONS_AUTHORIZATION.md` - Quick reference
- `VISUAL_DIAGRAMS_PERMISSIONS_EXCEPTIONS.md` - Diagrams

### Code Files
- `SecurityConfig.java` - Security configuration
- `GlobalHandler.java` - Exception handler
- `JwtAuthenticationFilter.java` - JWT filter
- `UserApp.java` - User entity
- `RoleApp.java` - Role entity
- `Permission.java` - Permission entity

### Database
- `005-security-tables.sql` - Security schema
- `permissions` table - All permissions
- `roles` table - All roles
- `role_permissions` table - Role-permission mapping
- `user_permissions` table - Custom user permissions

---

## 🚀 Quick Start

### 1. Check Permissions
```bash
# Get current user permissions
curl -X GET http://localhost:8089/api/v1/auth/profile \
  -H "Authorization: Bearer <token>"
```

### 2. Apply Permission to Endpoint
```java
@PostMapping
@PreAuthorize("hasAuthority('PRODUIT_CREATE')")
public ResponseEntity<ProduitResponseDTO> create(...) { }
```

### 3. Assign Permission to Role
```sql
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'RESPONSABLE_ACHATS'
AND p.name = 'PRODUIT_CREATE';
```

### 4. Test
```bash
curl -X POST http://localhost:8089/api/v1/produits \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"nom":"Product",...}'
```

---

## 📊 Summary Table

| Concept | Type | Example | Status |
|---------|------|---------|--------|
| Permissions | Fine-grained | PRODUIT_CREATE | ✅ Implemented |
| Exceptions | Filter | ExpiredJwtException | ✅ Implemented |
| Exceptions | Global | ResourceNotFoundException | ✅ Implemented |
| Authorization | Role-based | hasRole('ADMIN') | ✅ Implemented |
| Authorization | Permission-based | hasAuthority('PRODUIT_CREATE') | ✅ Implemented |
| Roles | ADMIN | Full access | ✅ Implemented |
| Roles | RESPONSABLE_ACHATS | Purchase mgmt | ✅ Implemented |
| Roles | MAGASINIER | Warehouse mgmt | ✅ Implemented |
| Roles | CHEF_ATELIER | Workshop mgmt | ✅ Implemented |

---

## ✅ All Documentation Complete!

You now have:
- ✅ Complete permissions guide
- ✅ Exception handling explanation
- ✅ Authorization patterns
- ✅ Role hierarchy
- ✅ Visual diagrams
- ✅ Code examples
- ✅ Best practices
- ✅ Quick reference

**Ready to implement! 🚀**
