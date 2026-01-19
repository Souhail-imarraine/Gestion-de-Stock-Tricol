# 📊 Visual Diagrams: Authentication Flow & 401/403

## 🔐 Complete Authentication Flow Diagram

```
┌──────────────────────────────────────────────────────────────────┐
│                    CLIENT REQUEST                                │
│                                                                  │
│  GET /api/v1/produits                                            │
│  Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...  │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────────┐
│              SPRING SECURITY FILTER CHAIN                        │
│                                                                  │
│  ┌────────────────────────────────────────────────────────────┐ │
│  │ 1. CORS Filter                                            │ │
│  │    - Check origin                                         │ │
│  │    - Add CORS headers                                     │ │
│  └────────────────────────────────────────────────────────────┘ │
│                              ↓                                   │
│  ┌────────────────────────────────────────────────────────────┐ │
│  │ 2. CSRF Filter (disabled)                                 │ │
│  │    - Skipped for stateless API                            │ │
│  └────────────────────────────────────────────────────────────┘ │
│                              ↓                                   │
│  ┌────────────────────────────────────────────────────────────┐ │
│  │ 3. Session Management Filter                              │ │
│  │    - SessionCreationPolicy.STATELESS                      │ │
│  │    - No session created                                   │ │
│  └────────────────────────────────────────────────────────────┘ │
│                              ↓                                   │
│  ┌────────────────────────────────────────────────────────────┐ │
│  │ 4. JwtAuthenticationFilter ← OUR CUSTOM FILTER            │ │
│  │                                                            │ │
│  │    doFilterInternal():                                     │ │
│  │    ┌──────────────────────────────────────────────────┐   │ │
│  │    │ 4.1 Extract Authorization header                │   │ │
│  │    │     authHeader = request.getHeader("Auth...")   │   │ │
│  │    │                                                  │   │ │
│  │    │ 4.2 Check if header exists                      │   │ │
│  │    │     if (authHeader == null)                     │   │ │
│  │    │         → Continue (public endpoint)            │   │ │
│  │    │                                                  │   │ │
│  │    │ 4.3 Extract JWT token                           │   │ │
│  │    │     jwt = authHeader.substring(7)               │   │ │
│  │    │     // Remove "Bearer " prefix                  │   │ │
│  │    │                                                  │   │ │
│  │    │ 4.4 Extract username from JWT                   │   │ │
│  │    │     username = jwtService.extractUsername(jwt)  │   │ │
│  │    │                                                  │   │ │
│  │    │ 4.5 Load user from database                     │   │ │
│  │    │     userDetails = userDetailsService            │   │ │
│  │    │         .loadUserByUsername(username)           │   │ │
│  │    │     // Returns UserApp with role & permissions  │   │ │
│  │    │                                                  │   │ │
│  │    │ 4.6 Validate JWT                                │   │ │
│  │    │     if (jwtService.isTokenValid(jwt, user))     │   │ │
│  │    │         ├─ Check signature                      │   │ │
│  │    │         ├─ Check expiration                     │   │ │
│  │    │         └─ Check username matches               │   │ │
│  │    │                                                  │   │ │
│  │    │ 4.7 Create authentication token                 │   │ │
│  │    │     authToken = new                             │   │ │
│  │    │         UsernamePasswordAuthenticationToken(    │   │ │
│  │    │             userDetails,                        │   │ │
│  │    │             null,                               │   │ │
│  │    │             userDetails.getAuthorities()        │   │ │
│  │    │         )                                        │   │ │
│  │    │                                                  │   │ │
│  │    │ 4.8 Set in SecurityContext                      │   │ │
│  │    │     SecurityContextHolder.getContext()          │   │ │
│  │    │         .setAuthentication(authToken)           │   │ │
│  │    │     // User now authenticated                   │   │ │
│  │    │                                                  │   │ │
│  │    │ 4.9 Continue to next filter                     │   │ │
│  │    │     filterChain.doFilter(request, response)     │   │ │
│  │    └──────────────────────────────────────────────────┘   │ │
│  │                                                            │ │
│  │    Exception Handling:                                     │ │
│  │    ├─ ExpiredJwtException → 401                           │ │
│  │    ├─ MalformedJwtException → 401                         │ │
│  │    ├─ SignatureException → 401                           │ │
│  │    └─ Other Exception → 401                              │ │
│  └────────────────────────────────────────────────────────────┘ │
│                              ↓                                   │
│  ┌────────────────────────────────────────────────────────────┐ │
│  │ 5. Authorization Filter                                   │ │
│  │                                                            │ │
│  │    Check @PreAuthorize annotation:                        │ │
│  │    @PreAuthorize("hasAuthority('PRODUIT_READ')")         │ │
│  │                                                            │ │
│  │    ├─ Get user authorities from SecurityContext           │ │
│  │    │  authorities = [ROLE_ADMIN, PRODUIT_READ, ...]      │ │
│  │    │                                                      │ │
│  │    ├─ Check if user has required authority               │ │
│  │    │  if (authorities.contains("PRODUIT_READ"))          │ │
│  │    │      → YES: Continue to controller                  │ │
│  │    │      → NO: Throw AccessDeniedException (403)        │ │
│  │    │                                                      │ │
│  │    └─ Exception Handler:                                 │ │
│  │       response.setStatus(403)                            │ │
│  │       response.write({"error":"Forbidden"})              │ │
│  └────────────────────────────────────────────────────────────┘ │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────────┐
│                    CONTROLLER METHOD                             │
│                                                                  │
│  @GetMapping                                                     │
│  @PreAuthorize("hasAuthority('PRODUIT_READ')")                  │
│  public ResponseEntity<List<ProduitResponseDTO>> list() {       │
│      return ResponseEntity.ok(service.list());                  │
│  }                                                              │
│                                                                  │
│  ✓ User authenticated (JWT valid)                               │
│  ✓ User authorized (has PRODUIT_READ)                           │
│  ✓ Execute method                                               │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────────┐
│                    SERVICE LAYER                                 │
│                                                                  │
│  public List<ProduitResponseDTO> list() {                       │
│      List<Produit> produits = produitRepository.findAll();      │
│      return produits.stream()                                   │
│          .map(produitMapper::toDTO)                             │
│          .collect(Collectors.toList());                         │
│  }                                                              │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────────┐
│                    HTTP RESPONSE                                 │
│                                                                  │
│  HTTP/1.1 200 OK                                                │
│  Content-Type: application/json                                 │
│                                                                  │
│  [                                                              │
│    {"id":1,"nom":"Product 1","reference":"REF001"},             │
│    {"id":2,"nom":"Product 2","reference":"REF002"}              │
│  ]                                                              │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

---

## 🚫 401 Unauthorized Flow

```
┌──────────────────────────────────────────────────────────────────┐
│                    CLIENT REQUEST                                │
│                                                                  │
│  GET /api/v1/produits                                            │
│  Authorization: Bearer eyJhbGc... (EXPIRED)                      │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────────┐
│              JwtAuthenticationFilter                             │
│                                                                  │
│  try {                                                           │
│      authHeader = "Bearer eyJhbGc..."                            │
│      jwt = "eyJhbGc..."                                          │
│      username = jwtService.extractUsername(jwt)                  │
│      userDetails = userDetailsService.loadUserByUsername(...)   │
│      isTokenValid(jwt, userDetails)                              │
│          ├─ Check signature ✓                                   │
│          ├─ Check expiration ✗ EXPIRED                          │
│          └─ Throw ExpiredJwtException                           │
│  }                                                               │
│  catch (ExpiredJwtException e) {                                │
│      response.setStatus(401)                                    │
│      response.setContentType("application/json")                │
│      response.getWriter().write(                                │
│          "{\"error\":\"Token expiré\",\"status\":401}"           │
│      )                                                          │
│      // STOP - Don't continue to controller                     │
│  }                                                               │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────────┐
│                    HTTP RESPONSE                                 │
│                                                                  │
│  HTTP/1.1 401 Unauthorized                                       │
│  Content-Type: application/json                                 │
│                                                                  │
│  {                                                              │
│    "error": "Token expiré",                                      │
│    "status": 401                                                │
│  }                                                              │
│                                                                  │
│  ⚠️ Controller NOT executed                                      │
│  ⚠️ Request stopped at filter                                    │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

---

## 🔒 403 Forbidden Flow

```
┌──────────────────────────────────────────────────────────────────┐
│                    CLIENT REQUEST                                │
│                                                                  │
│  POST /api/v1/produits                                           │
│  Authorization: Bearer eyJhbGc... (VALID)                        │
│  Body: {"nom":"Product","reference":"REF001"}                    │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────────┐
│              JwtAuthenticationFilter                             │
│                                                                  │
│  ✓ Extract token                                                │
│  ✓ Validate signature                                           │
│  ✓ Check expiration                                             │
│  ✓ Load user (MAGASINIER role)                                  │
│  ✓ Build authorities: [PRODUIT_READ, BON_SORTIE_CREATE]         │
│  ✓ Set SecurityContext                                          │
│  ✓ Continue to next filter                                      │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────────┐
│              Authorization Filter                                │
│                                                                  │
│  Check @PreAuthorize("hasAuthority('PRODUIT_CREATE')")          │
│                                                                  │
│  User authorities: [PRODUIT_READ, BON_SORTIE_CREATE]            │
│  Required: PRODUIT_CREATE                                       │
│                                                                  │
│  ✗ PRODUIT_CREATE not found                                     │
│  → Throw AccessDeniedException                                  │
│                                                                  │
│  accessDeniedHandler catches it:                                │
│  response.setStatus(403)                                        │
│  response.setContentType("application/json")                    │
│  response.getWriter().write(                                    │
│      "{\"error\":\"Forbidden\",\"status\":403}"                  │
│  )                                                              │
│  // STOP - Don't continue to controller                         │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
                              ↓
┌──────────────────────────────────────────────────────────────────┐
│                    HTTP RESPONSE                                 │
│                                                                  │
│  HTTP/1.1 403 Forbidden                                          │
│  Content-Type: application/json                                 │
│                                                                  │
│  {                                                              │
│    "error": "Forbidden",                                         │
│    "message": "Vous n'avez pas les permissions nécessaires",     │
│    "status": 403                                                │
│  }                                                              │
│                                                                  │
│  ⚠️ Controller NOT executed                                      │
│  ⚠️ Request stopped at authorization check                       │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

---

## 🔄 Decision Tree: 401 vs 403

```
Request arrives
    ↓
┌─────────────────────────────────────────┐
│ Is Authorization header present?        │
├─────────────────────────────────────────┤
│ NO  → Continue (public endpoint)        │
│ YES → Extract JWT                       │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Is JWT valid?                           │
├─────────────────────────────────────────┤
│ NO  → 401 Unauthorized                  │
│       (ExpiredJwtException,             │
│        MalformedJwtException, etc.)     │
│                                         │
│ YES → Load user & set SecurityContext   │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Check @PreAuthorize annotation          │
├─────────────────────────────────────────┤
│ User has required permission?           │
│                                         │
│ YES → Continue to controller            │
│ NO  → 403 Forbidden                     │
│       (AccessDeniedException)           │
└─────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────┐
│ Execute controller method               │
│ Return 200 OK with data                 │
└─────────────────────────────────────────┘
```

---

## 📊 Exception Handling Comparison

```
┌─────────────────────────────────────────────────────────────────┐
│                    401 UNAUTHORIZED                             │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│ When:   Authentication failed                                   │
│ Where:  JwtAuthenticationFilter                                 │
│ Cause:  - No token                                              │
│         - Expired token                                         │
│         - Invalid signature                                     │
│         - Malformed JWT                                         │
│                                                                 │
│ Handler:                                                        │
│ catch (ExpiredJwtException e) {                                 │
│     response.setStatus(401)                                     │
│     response.write({"error":"Token expiré"})                    │
│ }                                                               │
│                                                                 │
│ Response:                                                       │
│ HTTP 401 Unauthorized                                           │
│ {"error":"Token expiré","status":401}                           │
│                                                                 │
│ Next Step:                                                      │
│ Client must get new token from /api/v1/auth/login               │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────┐
│                    403 FORBIDDEN                                │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│ When:   Authorization failed                                    │
│ Where:  SecurityConfig.accessDeniedHandler                      │
│ Cause:  - Missing permission                                    │
│         - Wrong role                                            │
│         - Failed @PreAuthorize condition                        │
│                                                                 │
│ Handler:                                                        │
│ .accessDeniedHandler((request, response, ex) -> {              │
│     response.setStatus(403)                                     │
│     response.write({"error":"Forbidden"})                       │
│ })                                                              │
│                                                                 │
│ Response:                                                       │
│ HTTP 403 Forbidden                                              │
│ {"error":"Forbidden","status":403}                              │
│                                                                 │
│ Next Step:                                                      │
│ User must request permission from admin                         │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

---

## 🎯 Request Processing Timeline

```
Time    Event                           Status
────────────────────────────────────────────────────────────────
T0      Client sends request            
        GET /api/v1/produits
        Authorization: Bearer <token>
        
T1      CORS Filter                     Processing
        
T2      Session Management Filter       Processing
        
T3      JwtAuthenticationFilter         Processing
        ├─ Extract JWT
        ├─ Validate JWT
        ├─ Load user
        └─ Set SecurityContext
        
T4      Authorization Filter            Processing
        ├─ Check @PreAuthorize
        └─ Verify permissions
        
T5      Controller Method               Processing
        ├─ Call service
        ├─ Access database
        └─ Build response
        
T6      Response sent to client         Complete
        HTTP 200 OK
        [{"id":1,"nom":"Product 1"}]
```

---

## 💡 Key Points

```
✅ 401 = Authentication Problem
   - Token issue (invalid, expired, missing)
   - Handled in JwtAuthenticationFilter
   - Request stops at filter
   - Client needs new token

✅ 403 = Authorization Problem
   - Permission issue (user lacks permission)
   - Handled in SecurityConfig
   - Request stops at authorization check
   - User needs permission from admin

✅ Both return JSON error response
✅ Both prevent controller execution
✅ Both are handled before business logic
```
