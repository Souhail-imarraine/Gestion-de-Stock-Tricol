# 🚀 Quick Reference: Permissions & Authorization

## 📋 Permission Annotations

### Check Permission
```java
@PreAuthorize("hasAuthority('PRODUIT_CREATE')")
public ResponseEntity<ProduitResponseDTO> create(...) { }
```

### Check Role
```java
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<UserResponseDTO> getUser(...) { }
```

### Multiple Conditions (AND)
```java
@PreAuthorize("hasAuthority('PRODUIT_CREATE') and hasAuthority('PRODUIT_READ')")
public ResponseEntity<ProduitResponseDTO> create(...) { }
```

### Multiple Conditions (OR)
```java
@PreAuthorize("hasRole('ADMIN') or hasRole('RESPONSABLE_ACHATS')")
public ResponseEntity<List<CommandeResponseDTO>> list(...) { }
```

### Get Current User
```java
@GetMapping
public ResponseEntity<UserResponseDTO> getProfile(
        @AuthenticationPrincipal UserApp user) {
    return ResponseEntity.ok(userMapper.toDTO(user));
}
```

---

## ⚠️ Exception Quick Reference

### Throw Exceptions

```java
// Resource not found
throw new ResourceNotFoundException("Product not found");

// Duplicate resource
throw new DuplicateResourceException("Product already exists");

// Insufficient stock
throw new StockInsuffisantException("Not enough stock");

// Operation not allowed
throw new OperationNotAllowedException("Permission denied");
```

### Exception Responses

| Exception | Status | Handler |
|-----------|--------|---------|
| ResourceNotFoundException | 404 | GlobalHandler |
| DuplicateResourceException | 409 | GlobalHandler |
| StockInsuffisantException | 400 | GlobalHandler |
| OperationNotAllowedException | 403 | GlobalHandler |
| ExpiredJwtException | 401 | JwtAuthenticationFilter |
| MalformedJwtException | 401 | JwtAuthenticationFilter |

---

## 🔐 Authorization Patterns

### Pattern 1: Permission-Based
```java
@PostMapping
@PreAuthorize("hasAuthority('PRODUIT_CREATE')")
public ResponseEntity<ProduitResponseDTO> create(...) { }
```

### Pattern 2: Role-Based
```java
@PostMapping
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<ProduitResponseDTO> create(...) { }
```

### Pattern 3: Mixed
```java
@PostMapping
@PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUIT_CREATE')")
public ResponseEntity<ProduitResponseDTO> create(...) { }
```

### Pattern 4: Programmatic Check
```java
@PostMapping
public ResponseEntity<ProduitResponseDTO> create(
        @AuthenticationPrincipal UserApp user,
        @RequestBody ProduitRequestDTO request) {
    
    if (!user.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("PRODUIT_CREATE"))) {
        throw new OperationNotAllowedException("Permission denied");
    }
    
    return ResponseEntity.ok(produitService.create(request));
}
```

---

## 👥 Role Permissions Matrix

### ADMIN
```
✓ FOURNISSEUR_CREATE, UPDATE, DELETE, READ
✓ PRODUIT_CREATE, UPDATE, DELETE, READ, CONFIGURE_SEUIL
✓ COMMANDE_CREATE, UPDATE, VALIDATE, CANCEL, RECEIVE, READ
✓ STOCK_READ, VALORISATION_FIFO, HISTORIQUE
✓ BON_SORTIE_CREATE, VALIDATE, CANCEL, READ
✓ USER_MANAGE, AUDIT_VIEW
```

### RESPONSABLE_ACHATS
```
✓ FOURNISSEUR_CREATE, UPDATE, DELETE, READ
✓ PRODUIT_CREATE, UPDATE, DELETE, READ, CONFIGURE_SEUIL
✓ COMMANDE_CREATE, UPDATE, VALIDATE, CANCEL, READ
✓ STOCK_READ, VALORISATION_FIFO, HISTORIQUE
✓ BON_SORTIE_READ
```

### MAGASINIER
```
✓ FOURNISSEUR_READ
✓ PRODUIT_READ
✓ COMMANDE_RECEIVE, READ
✓ STOCK_READ, VALORISATION_FIFO, HISTORIQUE
✓ BON_SORTIE_CREATE, VALIDATE, CANCEL, READ
```

### CHEF_ATELIER
```
✓ PRODUIT_READ
✓ STOCK_READ, HISTORIQUE
✓ BON_SORTIE_CREATE, READ
```

---

## 🔄 Exception Flow

### Filter-Level (Authentication)
```
Request
  ↓
JwtAuthenticationFilter
  ├─ Valid JWT? → Continue
  ├─ Expired JWT? → 401 (Filter handles)
  ├─ Invalid JWT? → 401 (Filter handles)
  └─ No JWT? → Continue (public endpoint)
```

### Global Handler (Business Logic)
```
Controller Method
  ↓
Service Logic
  ├─ Success? → Return response
  ├─ Not found? → ResourceNotFoundException → 404
  ├─ Duplicate? → DuplicateResourceException → 409
  ├─ No stock? → StockInsuffisantException → 400
  └─ Not allowed? → OperationNotAllowedException → 403
  ↓
GlobalHandler catches exception
  ↓
Format error response
  ↓
Return to client
```

---

## 💻 Code Examples

### Example 1: Create with Permission Check
```java
@PostMapping
@PreAuthorize("hasAuthority('PRODUIT_CREATE')")
public ResponseEntity<ProduitResponseDTO> create(
        @Valid @RequestBody ProduitRequestDTO request) {
    
    if (produitRepository.existsByReference(request.getReference())) {
        throw new DuplicateResourceException("Reference already exists");
    }
    
    return ResponseEntity.status(201)
            .body(produitService.create(request));
}
```

### Example 2: Update with Role Check
```java
@PutMapping("/{id}")
@PreAuthorize("hasRole('ADMIN') or hasRole('RESPONSABLE_ACHATS')")
public ResponseEntity<ProduitResponseDTO> update(
        @PathVariable Long id,
        @Valid @RequestBody ProduitUpdatDTO request) {
    
    Produit produit = produitRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    
    return ResponseEntity.ok(produitService.update(id, request));
}
```

### Example 3: Delete with Admin Only
```java
@DeleteMapping("/{id}")
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<Void> delete(@PathVariable Long id) {
    
    Produit produit = produitRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    
    produitService.delete(id);
    return ResponseEntity.ok().build();
}
```

### Example 4: Complex Authorization
```java
@PostMapping("/{id}/validate")
@PreAuthorize("hasAuthority('COMMANDE_VALIDATE') and " +
              "(hasRole('ADMIN') or hasRole('RESPONSABLE_ACHATS'))")
public ResponseEntity<CommandeResponseDTO> validate(
        @PathVariable Long id,
        @AuthenticationPrincipal UserApp user) {
    
    CommandeFournisseur commande = commandeRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    
    if (!commande.getStatut().equals(StatutCommande.BROUILLON)) {
        throw new OperationNotAllowedException(
            "Only draft orders can be validated"
        );
    }
    
    return ResponseEntity.ok(commandeService.validate(id));
}
```

---

## 🎯 Best Practices

### ✅ DO
```java
// Use @PreAuthorize for declarative security
@PreAuthorize("hasAuthority('PRODUIT_CREATE')")
public ResponseEntity<ProduitResponseDTO> create(...) { }

// Throw specific exceptions
throw new ResourceNotFoundException("Product not found");

// Log security events
auditLogService.log(user, "CREATE_PRODUCT", "Product: " + id);

// Use @AuthenticationPrincipal for current user
public ResponseEntity<UserResponseDTO> getProfile(
        @AuthenticationPrincipal UserApp user) { }
```

### ❌ DON'T
```java
// Don't check permissions manually if @PreAuthorize works
if (user.getRole().equals("ADMIN")) { }  // Bad

// Don't throw generic exceptions
throw new Exception("Error");  // Bad

// Don't expose sensitive information in errors
throw new Exception("User password is wrong");  // Bad

// Don't hardcode permissions
if (permission.equals("ADMIN")) { }  // Bad
```

---

## 📞 Common Issues

### Issue 1: 403 Forbidden
**Cause**: User doesn't have required permission
**Solution**: Check @PreAuthorize annotation and user permissions

### Issue 2: 401 Unauthorized
**Cause**: Invalid or expired JWT token
**Solution**: Get new token from /api/v1/auth/login

### Issue 3: Exception not caught
**Cause**: Exception thrown in filter (not caught by GlobalHandler)
**Solution**: Use GlobalHandler for business logic, filter for auth

### Issue 4: Permission not applied
**Cause**: @PreAuthorize not on method
**Solution**: Add @PreAuthorize annotation to controller method

---

## 🔗 Related Files

- `PERMISSIONS_EXCEPTIONS_AUTHORIZATION_GUIDE.md` - Full guide
- `SecurityConfig.java` - Security configuration
- `GlobalHandler.java` - Exception handler
- `JwtAuthenticationFilter.java` - JWT filter
- `UserApp.java` - User entity with authorities
