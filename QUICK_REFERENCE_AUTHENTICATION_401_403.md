# 🚀 Quick Reference: Authentication Flow & 401/403

## 📋 Authentication Flow (Simple)

```
1. Client sends request with JWT
   GET /api/v1/produits
   Authorization: Bearer <token>

2. JwtAuthenticationFilter extracts JWT
   jwt = authHeader.substring(7)

3. Validate JWT
   - Check signature
   - Check expiration
   - Check username

4. Load user from database
   userDetails = userDetailsService.loadUserByUsername(username)

5. Build authorities (permissions)
   authorities = [ROLE_ADMIN, PRODUIT_READ, ...]

6. Set in SecurityContext
   SecurityContext.setAuthentication(authToken)

7. Check @PreAuthorize
   @PreAuthorize("hasAuthority('PRODUIT_READ')")
   User has PRODUIT_READ? YES → Continue

8. Execute controller method
   return ResponseEntity.ok(service.list())

9. Return response
   HTTP 200 OK
   [{"id":1,"nom":"Product 1"}]
```

---

## 🔴 401 Unauthorized

### When?
```
- No token provided
- Token expired
- Invalid signature
- Malformed JWT
- Wrong secret key
```

### Where?
```
JwtAuthenticationFilter
```

### How?
```java
catch (ExpiredJwtException e) {
    response.setStatus(401);
    response.write({"error":"Token expiré"});
}
```

### Response
```json
{
  "error": "Token expiré",
  "status": 401
}
```

### Fix
```bash
# Get new token
curl -X POST http://localhost:8089/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"user","password":"pass"}'
```

---

## 🔒 403 Forbidden

### When?
```
- User authenticated but lacks permission
- Missing required role
- @PreAuthorize condition fails
```

### Where?
```
SecurityConfig.accessDeniedHandler
```

### How?
```java
.accessDeniedHandler((request, response, ex) -> {
    response.setStatus(403);
    response.write({"error":"Forbidden"});
})
```

### Response
```json
{
  "error": "Forbidden",
  "message": "Vous n'avez pas les permissions nécessaires",
  "status": 403
}
```

### Fix
```
Request permission from admin
Admin assigns permission to user's role
```

---

## 🔄 Complete Code Example

### 1. Client Request
```bash
curl -X GET http://localhost:8089/api/v1/produits \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

### 2. JwtAuthenticationFilter
```java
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
```

### 3. SecurityConfig
```java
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
```

### 4. Controller
```java
@RestController
@RequestMapping("/api/v1/produits")
public class ProduitController {
    
    @GetMapping
    @PreAuthorize("hasAuthority('PRODUIT_READ')")
    public ResponseEntity<List<ProduitResponseDTO>> list() {
        return ResponseEntity.ok(service.list());
    }
}
```

### 5. Response
```json
HTTP 200 OK
[
  {"id":1,"nom":"Product 1","reference":"REF001"},
  {"id":2,"nom":"Product 2","reference":"REF002"}
]
```

---

## 📊 Comparison Table

| Aspect | 401 | 403 |
|--------|-----|-----|
| **Meaning** | Authentication failed | Authorization failed |
| **Cause** | Invalid/expired token | Missing permission |
| **Handler** | JwtAuthenticationFilter | SecurityConfig |
| **When** | Token issue | Permission issue |
| **Example** | Token expired | User is MAGASINIER, needs ADMIN |
| **Fix** | Get new token | Request permission |
| **Status** | 401 | 403 |

---

## 🎯 Troubleshooting

### Getting 401?
```
1. Check token format: "Bearer <token>"
2. Check token expiration
3. Check JWT secret is correct
4. Get new token from /api/v1/auth/login
```

### Getting 403?
```
1. Check @PreAuthorize annotation
2. Check user has required permission
3. Check user's role permissions
4. Request permission from admin
```

### Getting 200 but no data?
```
1. Check service returns data
2. Check database has data
3. Check user has READ permission
```

---

## 🔐 Security Flow Summary

```
Request
  ↓
JwtAuthenticationFilter
  ├─ Extract JWT
  ├─ Validate JWT
  ├─ Load user
  └─ Set SecurityContext
  ↓
Authorization Check
  ├─ Check @PreAuthorize
  └─ Verify permissions
  ↓
Controller
  ├─ Execute method
  └─ Return response
  ↓
Response
```

---

## 📝 Common Scenarios

### Scenario 1: Valid Request
```
Request: GET /api/v1/produits
Token: Valid
Permission: PRODUIT_READ ✓
Result: 200 OK with data
```

### Scenario 2: Expired Token
```
Request: GET /api/v1/produits
Token: Expired
Result: 401 Unauthorized
Fix: Get new token
```

### Scenario 3: Missing Permission
```
Request: POST /api/v1/produits
Token: Valid
Permission: PRODUIT_CREATE ✗
Result: 403 Forbidden
Fix: Request permission
```

### Scenario 4: No Token
```
Request: GET /api/v1/auth/login
Token: None
Result: 200 OK (public endpoint)
```

---

## 🚀 Quick Test

### Test 401
```bash
# Expired token
curl -X GET http://localhost:8089/api/v1/produits \
  -H "Authorization: Bearer invalid_token"

# Response: 401 Unauthorized
```

### Test 403
```bash
# Valid token but no permission
curl -X POST http://localhost:8089/api/v1/produits \
  -H "Authorization: Bearer <valid_token>" \
  -H "Content-Type: application/json" \
  -d '{"nom":"Product"}'

# Response: 403 Forbidden (if user lacks PRODUIT_CREATE)
```

### Test 200
```bash
# Valid token with permission
curl -X GET http://localhost:8089/api/v1/produits \
  -H "Authorization: Bearer <valid_token>"

# Response: 200 OK with data
```

---

## 📚 Related Files

- `AUTHENTICATION_FLOW_401_403_GUIDE.md` - Full guide
- `VISUAL_AUTHENTICATION_FLOW_401_403.md` - Diagrams
- `SecurityConfig.java` - Security configuration
- `JwtAuthenticationFilter.java` - JWT filter
- `JwtService.java` - JWT service
