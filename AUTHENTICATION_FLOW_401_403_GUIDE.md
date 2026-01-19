# 🔐 Authentication Flow & Exception Handling (401/403)

## 📋 Table of Contents
1. [Complete Authentication Flow](#complete-authentication-flow)
2. [Request Processing in Background](#request-processing-in-background)
3. [401 Unauthorized Exception](#401-unauthorized-exception)
4. [403 Forbidden Exception](#403-forbidden-exception)
5. [Code Implementation](#code-implementation)

---

## 🔄 Complete Authentication Flow

### Step-by-Step Flow

```
┌─────────────────────────────────────────────────────────────────┐
│ STEP 1: Client sends request with JWT token                    │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│ GET /api/v1/produits                                            │
│ Header: Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpX │
│                                                                 │
│ OR                                                              │
│                                                                 │
│ POST /api/v1/auth/login                                         │
│ Body: {"username":"user","password":"pass"}                     │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────────┐
│ STEP 2: Spring Security Filter Chain starts                    │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│ Request enters SecurityFilterChain                              │
│ ├─ CORS Filter                                                  │
│ ├─ CSRF Filter (disabled)                                       │
│ ├─ Session Management Filter                                    │
│ └─ JwtAuthenticationFilter ← Our custom filter                  │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────────┐
│ STEP 3: JwtAuthenticationFilter processes request              │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│ doFilterInternal() method:                                      │
│                                                                 │
│ 1. Extract Authorization header                                │
│    authHeader = request.getHeader("Authorization")             │
│                                                                 │
│ 2. Check if header exists and starts with "Bearer "            │
│    if (authHeader == null || !authHeader.startsWith("Bearer "))│
│        → Continue to next filter (public endpoint)             │
│                                                                 │
│ 3. Extract JWT token                                           │
│    jwt = authHeader.substring(7)  // Remove "Bearer "          │
│    // jwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."         │
│                                                                 │
│ 4. Extract username from JWT                                   │
│    username = jwtService.extractUsername(jwt)                  │
│    // username = "john_doe"                                    │
│                                                                 │
│ 5. Check if SecurityContext already has authentication         │
│    if (username != null && SecurityContext.getAuth() == null)  │
│                                                                 │
│ 6. Load user details from database                             │
│    userDetails = userDetailsService.loadUserByUsername(user)   │
│    // Loads UserApp with role and permissions                  │
│                                                                 │
│ 7. Validate JWT token                                          │
│    if (jwtService.isTokenValid(jwt, userDetails))              │
│        ├─ Check signature                                      │
│        ├─ Check expiration                                     │
│        └─ Check username matches                               │
│                                                                 │
│ 8. Create authentication token                                 │
│    authToken = new UsernamePasswordAuthenticationToken(        │
│        userDetails,                                            │
│        null,                                                   │
│        userDetails.getAuthorities()  // Permissions            │
│    )                                                           │
│                                                                 │
│ 9. Set authentication in SecurityContext                       │
│    SecurityContext.setAuthentication(authToken)                │
│    // Now user is authenticated for this request               │
│                                                                 │
│ 10. Continue to next filter                                    │
│     filterChain.doFilter(request, response)                    │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────────┐
│ STEP 4: Authorization Filter checks permissions                │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│ Check @PreAuthorize annotation:                                │
│                                                                 │
│ @PreAuthorize("hasAuthority('PRODUIT_READ')")                  │
│                                                                 │
│ 1. Get user authorities from SecurityContext                   │
│    authorities = [ROLE_ADMIN, PRODUIT_CREATE, PRODUIT_READ]    │
│                                                                 │
│ 2. Check if user has required authority                        │
│    if (authorities.contains("PRODUIT_READ"))                   │
│        → YES: Continue to controller                           │
│        → NO: Throw AccessDeniedException (403)                 │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────────┐
│ STEP 5: Controller method executes                             │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│ @GetMapping                                                     │
│ @PreAuthorize("hasAuthority('PRODUIT_READ')")                  │
│ public ResponseEntity<List<ProduitResponseDTO>> list() {       │
│     return ResponseEntity.ok(service.list());                  │
│ }                                                              │
│                                                                 │
│ 1. Call service method                                         │
│ 2. Service accesses database                                   │
│ 3. Return response                                             │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────────┐
│ STEP 6: Response sent to client                                │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│ HTTP/1.1 200 OK                                                │
│ Content-Type: application/json                                 │
│                                                                 │
│ [                                                              │
│   {"id":1,"nom":"Product 1","reference":"REF001"},             │
│   {"id":2,"nom":"Product 2","reference":"REF002"}              │
│ ]                                                              │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

---

## 🔧 Request Processing in Background

### JwtAuthenticationFilter Code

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
            // STEP 1: Extract Authorization header
            final String authHeader = request.getHeader("Authorization");
            final String jwt;
            final String username;

            // STEP 2: Check if header exists and has Bearer token
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                // No token = public endpoint, continue
                filterChain.doFilter(request, response);
                return;
            }

            // STEP 3: Extract JWT (remove "Bearer " prefix)
            jwt = authHeader.substring(7);

            // STEP 4: Extract username from JWT
            username = jwtService.extractUsername(jwt);

            // STEP 5: Check if user not already authenticated
            if (username != null && 
                SecurityContextHolder.getContext().getAuthentication() == null) {
                
                // STEP 6: Load user from database
                UserDetails userDetails = this.userDetailsService
                    .loadUserByUsername(username);

                // STEP 7: Validate JWT token
                if (jwtService.isTokenValid(jwt, userDetails)) {
                    
                    // STEP 8: Create authentication token
                    UsernamePasswordAuthenticationToken authToken = 
                        new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()  // Permissions
                        );
                    
                    // STEP 9: Add request details
                    authToken.setDetails(
                        new WebAuthenticationDetailsSource()
                            .buildDetails(request)
                    );
                    
                    // STEP 10: Set in SecurityContext
                    SecurityContextHolder.getContext()
                        .setAuthentication(authToken);
                }
            }
            
            // STEP 11: Continue to next filter
            filterChain.doFilter(request, response);

        } catch (ExpiredJwtException e) {
            // Token expired → 401
            handleAuthenticationError(response, "Token expiré", 401);
        } catch (MalformedJwtException e) {
            // Invalid token format → 401
            handleAuthenticationError(response, "Token invalide", 401);
        } catch (SignatureException e) {
            // Invalid signature → 401
            handleAuthenticationError(response, "Signature invalide", 401);
        } catch (Exception e) {
            // Other errors → 401
            handleAuthenticationError(response, "Erreur d'authentification", 401);
        }
    }

    private void handleAuthenticationError(
            HttpServletResponse response,
            String message,
            int status) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write(
            "{\"error\":\"" + message + "\",\"status\":" + status + "}"
        );
    }
}
```

### SecurityConfig Exception Handling

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) 
            throws Exception {
        http
            .exceptionHandling(ex -> ex
                // Handle 401 (Authentication failed)
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(401);
                    response.setContentType("application/json");
                    response.getWriter().write(
                        "{" +
                        "\"error\":\"Unauthorized\"," +
                        "\"message\":\"Token invalide ou expiré\"," +
                        "\"status\":401" +
                        "}"
                    );
                })
                
                // Handle 403 (Authorization failed)
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(403);
                    response.setContentType("application/json");
                    response.getWriter().write(
                        "{" +
                        "\"error\":\"Forbidden\"," +
                        "\"message\":\"Vous n'avez pas les permissions nécessaires\"," +
                        "\"status\":403" +
                        "}"
                    );
                })
            );
        
        return http.build();
    }
}
```

---

## 🚫 401 Unauthorized Exception

### What is 401?

```
401 = Authentication Failed
      User identity cannot be verified
      Token is invalid, expired, or missing
```

### When 401 is thrown?

```
1. No token provided
   GET /api/v1/produits
   (No Authorization header)

2. Invalid token format
   Authorization: Bearer invalid_token_format

3. Expired token
   Authorization: Bearer eyJhbGc... (expired)

4. Invalid signature
   Authorization: Bearer eyJhbGc... (wrong secret)

5. Malformed JWT
   Authorization: Bearer not.a.jwt
```

### 401 Handling Flow

```
Request arrives
    ↓
JwtAuthenticationFilter.doFilterInternal()
    ↓
try {
    Extract JWT
    Validate JWT
    Load user
} catch (ExpiredJwtException e) {
    ↓
    handleAuthenticationError(response, "Token expiré", 401)
    ↓
    response.setStatus(401)
    response.write({"error":"Token expiré","status":401})
    ↓
    Return to client (don't continue to controller)
}
```

### 401 Response Example

```json
{
  "error": "Unauthorized",
  "message": "Token invalide ou expiré",
  "status": 401
}
```

### Code: How 401 is handled

```java
// In JwtAuthenticationFilter
catch (ExpiredJwtException e) {
    response.setStatus(401);
    response.setContentType("application/json");
    response.getWriter().write(
        "{\"error\":\"Token expiré\",\"status\":401}"
    );
    // Stop processing - don't call filterChain.doFilter()
}

// In SecurityConfig
.authenticationEntryPoint((request, response, authException) -> {
    response.setStatus(401);
    response.setContentType("application/json");
    response.getWriter().write(
        "{\"error\":\"Unauthorized\",\"status\":401}"
    );
})
```

---

## 🔒 403 Forbidden Exception

### What is 403?

```
403 = Authorization Failed
      User is authenticated but doesn't have permission
      User lacks required role or permission
```

### When 403 is thrown?

```
1. Missing permission
   @PreAuthorize("hasAuthority('PRODUIT_CREATE')")
   User has: [PRODUIT_READ]
   → 403 (doesn't have PRODUIT_CREATE)

2. Wrong role
   @PreAuthorize("hasRole('ADMIN')")
   User role: MAGASINIER
   → 403 (not ADMIN)

3. Complex condition fails
   @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUIT_DELETE')")
   User: MAGASINIER without PRODUIT_DELETE
   → 403 (neither condition met)
```

### 403 Handling Flow

```
Request arrives with valid JWT
    ↓
JwtAuthenticationFilter validates JWT ✓
    ↓
SecurityContext has authentication ✓
    ↓
Authorization Filter checks @PreAuthorize
    ↓
Check: hasAuthority('PRODUIT_CREATE')?
    ↓
User authorities: [ROLE_MAGASINIER, PRODUIT_READ]
    ↓
PRODUIT_CREATE not found
    ↓
Throw AccessDeniedException
    ↓
accessDeniedHandler catches it
    ↓
response.setStatus(403)
response.write({"error":"Forbidden","status":403})
    ↓
Return to client (don't call controller)
```

### 403 Response Example

```json
{
  "error": "Forbidden",
  "message": "Vous n'avez pas les permissions nécessaires",
  "status": 403
}
```

### Code: How 403 is handled

```java
// In SecurityConfig
.accessDeniedHandler((request, response, accessDeniedException) -> {
    response.setStatus(403);
    response.setContentType("application/json");
    response.getWriter().write(
        "{" +
        "\"error\":\"Forbidden\"," +
        "\"message\":\"Vous n'avez pas les permissions nécessaires\"," +
        "\"status\":403" +
        "}"
    );
})

// In Controller
@PreAuthorize("hasAuthority('PRODUIT_CREATE')")
public ResponseEntity<ProduitResponseDTO> create(...) {
    // If user doesn't have PRODUIT_CREATE
    // → 403 is thrown before this method executes
}
```

---

## 💻 Code Implementation

### Complete Authentication Flow Code

```java
// 1. Client sends request
GET /api/v1/produits
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...

// 2. JwtAuthenticationFilter processes
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        
        try {
            // Extract token
            String authHeader = request.getHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                filterChain.doFilter(request, response);
                return;
            }
            
            String jwt = authHeader.substring(7);
            String username = jwtService.extractUsername(jwt);
            
            if (username != null && 
                SecurityContextHolder.getContext().getAuthentication() == null) {
                
                UserDetails userDetails = 
                    userDetailsService.loadUserByUsername(username);
                
                if (jwtService.isTokenValid(jwt, userDetails)) {
                    UsernamePasswordAuthenticationToken authToken = 
                        new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities()
                        );
                    SecurityContextHolder.getContext()
                        .setAuthentication(authToken);
                }
            }
            
            filterChain.doFilter(request, response);
            
        } catch (ExpiredJwtException e) {
            // 401: Token expired
            response.setStatus(401);
            response.setContentType("application/json");
            response.getWriter().write(
                "{\"error\":\"Token expiré\",\"status\":401}"
            );
        }
    }
}

// 3. SecurityConfig handles exceptions
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) 
            throws Exception {
        http
            .exceptionHandling(ex -> ex
                // 401 Handler
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(401);
                    response.setContentType("application/json");
                    response.getWriter().write(
                        "{\"error\":\"Unauthorized\",\"status\":401}"
                    );
                })
                // 403 Handler
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(403);
                    response.setContentType("application/json");
                    response.getWriter().write(
                        "{\"error\":\"Forbidden\",\"status\":403}"
                    );
                })
            );
        
        return http.build();
    }
}

// 4. Controller with authorization
@RestController
@RequestMapping("/api/v1/produits")
public class ProduitController {
    
    @GetMapping
    @PreAuthorize("hasAuthority('PRODUIT_READ')")
    public ResponseEntity<List<ProduitResponseDTO>> list() {
        // If user doesn't have PRODUIT_READ → 403
        // If token invalid → 401
        // Otherwise → 200 with data
        return ResponseEntity.ok(service.list());
    }
}
```

---

## 📊 Comparison: 401 vs 403

| Aspect | 401 Unauthorized | 403 Forbidden |
|--------|------------------|---------------|
| **Meaning** | Authentication failed | Authorization failed |
| **When** | Invalid/expired token | Valid token but no permission |
| **Cause** | No token, expired token, invalid signature | Missing permission/role |
| **Handler** | JwtAuthenticationFilter | SecurityConfig.accessDeniedHandler |
| **Example** | Token expired | User is MAGASINIER, needs ADMIN |
| **Response** | `{"error":"Token expiré"}` | `{"error":"Forbidden"}` |
| **Next Step** | Get new token | Request permission from admin |

---

## 🔄 Complete Request-Response Cycle

### Scenario 1: Valid Request (200 OK)

```
Client Request:
  GET /api/v1/produits
  Authorization: Bearer <valid_token>
  
↓

JwtAuthenticationFilter:
  ✓ Extract token
  ✓ Validate signature
  ✓ Check expiration
  ✓ Load user
  ✓ Set SecurityContext
  
↓

Authorization Check:
  ✓ User has PRODUIT_READ permission
  
↓

Controller:
  ✓ Execute method
  ✓ Return data
  
↓

Response:
  HTTP 200 OK
  [{"id":1,"nom":"Product 1"}]
```

### Scenario 2: Expired Token (401)

```
Client Request:
  GET /api/v1/produits
  Authorization: Bearer <expired_token>
  
↓

JwtAuthenticationFilter:
  ✓ Extract token
  ✓ Validate signature
  ✗ Check expiration → ExpiredJwtException
  
↓

Exception Handler:
  response.setStatus(401)
  response.write({"error":"Token expiré"})
  
↓

Response:
  HTTP 401 Unauthorized
  {"error":"Token expiré","status":401}
```

### Scenario 3: Missing Permission (403)

```
Client Request:
  POST /api/v1/produits
  Authorization: Bearer <valid_token>
  
↓

JwtAuthenticationFilter:
  ✓ Extract token
  ✓ Validate signature
  ✓ Check expiration
  ✓ Load user (MAGASINIER role)
  ✓ Set SecurityContext
  
↓

Authorization Check:
  @PreAuthorize("hasAuthority('PRODUIT_CREATE')")
  User authorities: [PRODUIT_READ]
  ✗ PRODUIT_CREATE not found → AccessDeniedException
  
↓

Exception Handler:
  response.setStatus(403)
  response.write({"error":"Forbidden"})
  
↓

Response:
  HTTP 403 Forbidden
  {"error":"Forbidden","status":403}
```

---

## 🎯 Summary

### Authentication Flow
1. Client sends request with JWT token
2. JwtAuthenticationFilter extracts and validates JWT
3. User loaded from database
4. Authorities (permissions) extracted
5. SecurityContext set with authentication
6. Request continues to controller

### 401 Handling
- **When**: Token invalid, expired, or missing
- **Where**: JwtAuthenticationFilter
- **Response**: 401 Unauthorized
- **Action**: Client must get new token

### 403 Handling
- **When**: User authenticated but lacks permission
- **Where**: SecurityConfig.accessDeniedHandler
- **Response**: 403 Forbidden
- **Action**: Client must request permission from admin

### Key Points
✅ 401 = Authentication problem (token issue)
✅ 403 = Authorization problem (permission issue)
✅ Filter handles 401 (early exit)
✅ SecurityConfig handles 403 (after authentication)
✅ Both return JSON error response
