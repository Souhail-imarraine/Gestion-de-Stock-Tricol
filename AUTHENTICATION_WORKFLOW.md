# 🔐 Authentication & Authorization Workflow - Tricol Supplier Chain

## 📋 Table des Matières
1. [Architecture Globale](#architecture-globale)
2. [Workflow d'Authentification](#workflow-dauthentification)
3. [Workflow d'Autorisation](#workflow-dautorisation)
4. [Gestion des Erreurs (401 vs 403)](#gestion-des-erreurs)
5. [Flux Détaillé par Scénario](#flux-détaillé-par-scénario)

---

## 🏗️ Architecture Globale

```
┌─────────────┐
│   Client    │
│  (Postman)  │
└──────┬──────┘
       │ HTTP Request
       ▼
┌─────────────────────────────────────────────────────────┐
│              Spring Security Filter Chain                │
├─────────────────────────────────────────────────────────┤
│  1. JwtAuthenticationFilter                             │
│  2. UsernamePasswordAuthenticationFilter                │
│  3. ExceptionTranslationFilter                          │
│  4. FilterSecurityInterceptor                           │
└──────┬──────────────────────────────────────────────────┘
       │
       ▼
┌─────────────────────────────────────────────────────────┐
│              Controller Layer                            │
│  - AuthController                                        │
│  - FournisseurController                                 │
│  - etc...                                                │
└──────┬──────────────────────────────────────────────────┘
       │
       ▼
┌─────────────────────────────────────────────────────────┐
│              Service Layer                               │
│  - AuthServiceImpl                                       │
│  - UserDetailsServiceImpl                                │
└──────┬──────────────────────────────────────────────────┘
       │
       ▼
┌─────────────────────────────────────────────────────────┐
│              Repository Layer                            │
│  - UserRepository                                        │
│  - RoleRepository                                        │
└─────────────────────────────────────────────────────────┘
```

---

## 🔑 Workflow d'Authentification (Login)

### Étape 1: Requête Client
```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "admin123"
}
```

### Étape 2: Passage par SecurityConfig
**Fichier**: `SecurityConfig.java`
```java
.requestMatchers("/api/v1/auth/**").permitAll()
```
✅ Endpoint public → Pas de vérification JWT

### Étape 3: AuthController reçoit la requête
**Fichier**: `AuthController.java`
```java
@PostMapping("/login")
public ResponseEntity<AuthResponseDTO> login(@RequestBody LoginRequestDTO request)
```

### Étape 4: AuthServiceImpl - Authentification
**Fichier**: `AuthServiceImpl.java`

```java
// 1. Tentative d'authentification
authenticationManager.authenticate(
    new UsernamePasswordAuthenticationToken(
        request.getUsername(),
        request.getPassword()
    )
);
```

#### 🔍 Que se passe-t-il en arrière-plan ?

**A. AuthenticationManager délègue à DaoAuthenticationProvider**

**B. DaoAuthenticationProvider appelle UserDetailsService**
```java
// UserDetailsServiceImpl.java
@Override
public UserDetails loadUserByUsername(String username) {
    return userRepository.findByUsername(username)
        .orElseThrow(() -> new UsernameNotFoundException("Utilisateur non trouvé"));
}
```

**C. Vérification du mot de passe**
```java
// DaoAuthenticationProvider compare:
passwordEncoder.matches(rawPassword, encodedPassword)
```

### Étape 5: Génération des Tokens (si succès)
**Fichier**: `JwtService.java`
```java
public String generateToken(UserDetails userDetails) {
    return Jwts.builder()
        .subject(userDetails.getUsername())
        .issuedAt(new Date())
        .expiration(new Date(System.currentTimeMillis() + jwtExpiration))
        .signWith(getSigningKey())
        .compact();
}
```

### Étape 6: Réponse au Client
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "550e8400-e29b-41d4-a716-446655440000",
  "tokenType": "Bearer",
  "user": {
    "id": 1,
    "username": "admin",
    "email": "admin@tricol.com",
    "role": "ADMIN",
    "permissions": ["FOURNISSEUR_CREATE", "FOURNISSEUR_READ", ...]
  }
}
```

---

## 🛡️ Workflow d'Autorisation (Accès Ressource Protégée)

### Étape 1: Requête avec Token
```http
GET /api/v1/fournisseurs
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

### Étape 2: JwtAuthenticationFilter (Premier Filtre)
**Fichier**: `JwtAuthenticationFilter.java`

```java
@Override
protected void doFilterInternal(HttpServletRequest request, 
                                 HttpServletResponse response, 
                                 FilterChain filterChain) {
    
    // 1. Extraire le header Authorization
    final String authHeader = request.getHeader("Authorization");
    
    // 2. Vérifier format "Bearer token"
    if (authHeader == null || !authHeader.startsWith("Bearer ")) {
        filterChain.doFilter(request, response);
        return; // ❌ Pas de token → 401 via AuthenticationEntryPoint
    }
    
    // 3. Extraire le JWT
    jwt = authHeader.substring(7);
    
    try {
        // 4. Extraire username du token
        username = jwtService.extractUsername(jwt);
        
        // 5. Charger l'utilisateur
        UserDetails userDetails = userDetailsService.loadUserByUsername(username);
        
        // 6. Valider le token
        if (jwtService.isTokenValid(jwt, userDetails)) {
            // 7. Créer l'authentification
            UsernamePasswordAuthenticationToken authToken = 
                new UsernamePasswordAuthenticationToken(
                    userDetails,
                    null,
                    userDetails.getAuthorities() // ✅ Permissions chargées ici
                );
            
            // 8. Stocker dans SecurityContext
            SecurityContextHolder.getContext().setAuthentication(authToken);
        }
    } catch (Exception e) {
        // ❌ Token invalide/expiré → 401
    }
    
    filterChain.doFilter(request, response);
}
```

### Étape 3: Vérification des Permissions
**Fichier**: `FournisseurController.java`
```java
@PreAuthorize("hasAuthority('FOURNISSEUR_READ')")
@GetMapping
public ResponseEntity<List<FournisseurResponseDTO>> getAllFournisseurs()
```

#### 🔍 Comment @PreAuthorize fonctionne ?

**A. Spring Security vérifie les authorities dans SecurityContext**
```java
// UserApp.java - getAuthorities()
@Override
public Collection<? extends GrantedAuthority> getAuthorities() {
    Set<GrantedAuthority> authorities = new HashSet<>();
    
    // Ajouter le rôle
    if (role != null) {
        authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getName()));
        
        // Ajouter les permissions du rôle
        role.getPermissions().forEach(permission ->
            authorities.add(new SimpleGrantedAuthority(permission.getName().name()))
        );
    }
    
    // Gérer les permissions personnalisées
    for (UserPermission up : customPermissions) {
        if (up.isGranted()) {
            authorities.add(new SimpleGrantedAuthority(up.getPermission().getName().name()));
        } else {
            authorities.remove(...); // Permission révoquée
        }
    }
    
    return authorities;
}
```

**B. Comparaison**
```
Authorities de l'utilisateur: [ROLE_ADMIN, FOURNISSEUR_READ, FOURNISSEUR_CREATE, ...]
Permission requise: FOURNISSEUR_READ
Résultat: ✅ MATCH → Accès autorisé
```

### Étape 4: Exécution du Controller
Si autorisé → Le controller s'exécute normalement

---

## ⚠️ Gestion des Erreurs (401 vs 403)

### 🔴 Erreur 401 - Unauthorized (Problème d'Authentification)

#### Scénario 1: Mauvais Username/Password
```
Client → AuthController → AuthServiceImpl
                              ↓
                    authenticationManager.authenticate()
                              ↓
                    DaoAuthenticationProvider
                              ↓
                    passwordEncoder.matches() ❌
                              ↓
                    throw BadCredentialsException
                              ↓
                    GlobalHandler.handleBadCredentials()
                              ↓
                    Response: 401 "Nom d'utilisateur ou mot de passe incorrect"
```

**Fichier impliqué**: `GlobalHandler.java`
```java
@ExceptionHandler(BadCredentialsException.class)
public ResponseEntity<HashMap<String, String>> handleBadCredentials(BadCredentialsException ex) {
    HashMap<String, String> errors = new HashMap<>();
    errors.put("error", "Nom d'utilisateur ou mot de passe incorrect");
    errors.put("status", "401");
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errors);
}
```

#### Scénario 2: Token Invalide/Expiré
```
Client → JwtAuthenticationFilter
              ↓
        jwtService.extractUsername(jwt) ❌
              ↓
        catch (ExpiredJwtException)
              ↓
        SecurityConfig.authenticationEntryPoint()
              ↓
        Response: 401 "Token invalide ou expiré"
```

**Fichier impliqué**: `SecurityConfig.java`
```java
.authenticationEntryPoint((request, response, authException) -> {
    response.setStatus(401);
    response.setContentType("application/json");
    response.getWriter().write("{\"error\":\"Token invalide ou expiré\",\"status\":\"401\"}");
})
```

#### Scénario 3: Pas de Token
```
Client (sans header Authorization) → JwtAuthenticationFilter
                                            ↓
                                    authHeader == null ✅
                                            ↓
                                    filterChain.doFilter() (continue)
                                            ↓
                                    SecurityContext vide
                                            ↓
                                    FilterSecurityInterceptor
                                            ↓
                                    .anyRequest().authenticated() ❌
                                            ↓
                                    authenticationEntryPoint()
                                            ↓
                                    Response: 401 "Token invalide ou expiré"
```

### 🟠 Erreur 403 - Forbidden (Problème d'Autorisation)

#### Scénario: Token Valide mais Pas de Permission
```
Client (avec token valide) → JwtAuthenticationFilter
                                    ↓
                            Token validé ✅
                                    ↓
                            SecurityContext rempli avec authorities
                                    ↓
                            Controller @PreAuthorize("hasAuthority('FOURNISSEUR_DELETE')")
                                    ↓
                            Vérification authorities
                                    ↓
                            User authorities: [FOURNISSEUR_READ, STOCK_READ]
                            Required: FOURNISSEUR_DELETE
                                    ↓
                            ❌ PAS DE MATCH
                                    ↓
                            throw AccessDeniedException
                                    ↓
                            SecurityConfig.accessDeniedHandler()
                                    ↓
                            Response: 403 "Access Denied"
```

**Fichier impliqué**: `SecurityConfig.java`
```java
.accessDeniedHandler((request, response, accessDeniedException) -> {
    response.setStatus(403);
    response.setContentType("application/json");
    response.getWriter().write("{\"error\":\"Access Denied\",\"status\":\"403\"}");
})
```

---

## 📊 Flux Détaillé par Scénario

### ✅ Scénario 1: Login Réussi
```
1. POST /api/v1/auth/login {"username":"admin","password":"admin123"}
2. SecurityConfig → Endpoint public ✅
3. AuthController.login()
4. AuthServiceImpl.login()
5. authenticationManager.authenticate()
   ├─ DaoAuthenticationProvider
   ├─ UserDetailsServiceImpl.loadUserByUsername("admin")
   ├─ userRepository.findByUsername("admin") → UserApp trouvé ✅
   └─ passwordEncoder.matches("admin123", "$2a$10$...") → true ✅
6. JwtService.generateToken(user) → "eyJhbGc..."
7. RefreshToken créé et sauvegardé
8. Response 200 avec tokens et user info
```

### ❌ Scénario 2: Mauvais Password
```
1. POST /api/v1/auth/login {"username":"admin","password":"wrong"}
2. SecurityConfig → Endpoint public ✅
3. AuthController.login()
4. AuthServiceImpl.login()
5. authenticationManager.authenticate()
   ├─ DaoAuthenticationProvider
   ├─ UserDetailsServiceImpl.loadUserByUsername("admin") → UserApp trouvé ✅
   └─ passwordEncoder.matches("wrong", "$2a$10$...") → false ❌
6. throw BadCredentialsException
7. GlobalHandler.handleBadCredentials()
8. Response 401 {"error":"Nom d'utilisateur ou mot de passe incorrect","status":"401"}
```

### ❌ Scénario 3: Username Inexistant
```
1. POST /api/v1/auth/login {"username":"unknown","password":"admin123"}
2. SecurityConfig → Endpoint public ✅
3. AuthController.login()
4. AuthServiceImpl.login()
5. authenticationManager.authenticate()
   ├─ DaoAuthenticationProvider
   └─ UserDetailsServiceImpl.loadUserByUsername("unknown")
       └─ userRepository.findByUsername("unknown") → Optional.empty() ❌
6. throw UsernameNotFoundException
7. GlobalHandler.handleUsernameNotFound()
8. Response 401 {"error":"Nom d'utilisateur ou mot de passe incorrect","status":"401"}
```

### ❌ Scénario 4: Token Expiré
```
1. GET /api/v1/fournisseurs
   Header: Authorization: Bearer <expired_token>
2. JwtAuthenticationFilter.doFilterInternal()
3. jwt = authHeader.substring(7)
4. jwtService.extractUsername(jwt)
   └─ Jwts.parser().verify() → throw ExpiredJwtException ❌
5. catch (Exception e) → logger.error()
6. filterChain.doFilter() (continue sans authentification)
7. FilterSecurityInterceptor → SecurityContext vide
8. .anyRequest().authenticated() ❌
9. authenticationEntryPoint()
10. Response 401 {"error":"Token invalide ou expiré","status":"401"}
```

### ❌ Scénario 5: Pas de Permission (403)
```
1. GET /api/v1/fournisseurs (DELETE)
   Header: Authorization: Bearer <valid_token>
2. JwtAuthenticationFilter.doFilterInternal()
3. Token validé ✅
4. UserDetails chargé avec authorities: [FOURNISSEUR_READ, STOCK_READ]
5. SecurityContext.setAuthentication(authToken) ✅
6. FournisseurController.deleteFournisseur()
   @PreAuthorize("hasAuthority('FOURNISSEUR_DELETE')")
7. Spring Security vérifie authorities
   User: [FOURNISSEUR_READ, STOCK_READ]
   Required: FOURNISSEUR_DELETE
   Result: ❌ NO MATCH
8. throw AccessDeniedException
9. accessDeniedHandler()
10. Response 403 {"error":"Access Denied","status":"403"}
```

### ❌ Scénario 6: Username Déjà Existant (409)
```
1. POST /api/v1/auth/register {"username":"admin",...}
2. SecurityConfig → Endpoint public ✅
3. AuthController.register()
4. AuthServiceImpl.register()
5. userRepository.existsByUsername("admin") → true ❌
6. throw new IllegalArgumentException("Ce nom d'utilisateur existe déjà")
7. GlobalHandler.handleIllegalArgument()
8. Response 409 {"error":"Ce nom d'utilisateur existe déjà","status":"409"}
```

---

## 🔧 Fichiers Clés et Leurs Rôles

| Fichier | Rôle | Quand Intervient |
|---------|------|------------------|
| **SecurityConfig.java** | Configuration sécurité, endpoints publics, handlers 401/403 | Toutes les requêtes |
| **JwtAuthenticationFilter.java** | Validation JWT, extraction user | Requêtes avec token |
| **UserDetailsServiceImpl.java** | Chargement utilisateur depuis DB | Login + validation token |
| **AuthServiceImpl.java** | Logique métier authentification | Login, register, refresh |
| **JwtService.java** | Génération/validation JWT | Création token + validation |
| **GlobalHandler.java** | Gestion exceptions globales | Erreurs 400/401/403/409/500 |
| **UserApp.java** | Entity + UserDetails, calcul authorities | Chargement permissions |

---

## 📝 Résumé des Codes HTTP

| Code | Signification | Quand | Fichier Handler |
|------|---------------|-------|-----------------|
| **200** | Succès | Login/Register réussi | - |
| **400** | Bad Request | Validation errors | GlobalHandler |
| **401** | Unauthorized | Mauvais credentials, token invalide/expiré, pas de token | GlobalHandler + SecurityConfig |
| **403** | Forbidden | Token valide mais pas de permission | SecurityConfig |
| **404** | Not Found | Ressource inexistante | GlobalHandler |
| **409** | Conflict | Username/email déjà existant | GlobalHandler |
| **500** | Server Error | Erreur interne | GlobalHandler |

---

## 🎯 Points Clés à Retenir

1. **401 = Problème d'AUTHENTIFICATION** (Qui êtes-vous ?)
   - Mauvais username/password
   - Token invalide/expiré
   - Pas de token

2. **403 = Problème d'AUTORISATION** (Que pouvez-vous faire ?)
   - Token valide ✅
   - Mais pas la permission requise ❌

3. **Ordre des Filtres Important**
   - JwtAuthenticationFilter AVANT les autres
   - Vérifie token → Charge user → Remplit SecurityContext

4. **Authorities = Rôle + Permissions**
   - Calculées dynamiquement dans `UserApp.getAuthorities()`
   - Incluent permissions du rôle + permissions custom

5. **Exception Handlers**
   - GlobalHandler pour exceptions métier
   - SecurityConfig pour exceptions sécurité (filtres)
