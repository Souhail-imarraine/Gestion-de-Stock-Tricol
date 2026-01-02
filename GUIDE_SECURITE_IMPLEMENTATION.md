# Guide d'Implémentation - Sécurité OAuth2 + JWT
## Application Tricol - Gestion des Approvisionnements

---

## 📋 Table des Matières

1. [Vue d'ensemble](#1-vue-densemble)
2. [Architecture de Sécurité](#2-architecture-de-sécurité)
3. [Prérequis et Dépendances](#3-prérequis-et-dépendances)
4. [Structure du Projet](#4-structure-du-projet)
5. [Configuration des Entités](#5-configuration-des-entités)
6. [Configuration JWT](#6-configuration-jwt)
7. [Configuration Spring Security](#7-configuration-spring-security)
8. [Implémentation des Services](#8-implémentation-des-services)
9. [Protection des Endpoints](#9-protection-des-endpoints)
10. [Matrice des Permissions](#10-matrice-des-permissions)
11. [Tests de Sécurité](#11-tests-de-sécurité)
12. [Configuration Keycloak (OAuth2)](#12-configuration-keycloak-oauth2)
13. [Déploiement avec Docker](#13-déploiement-avec-docker)
14. [Bonnes Pratiques](#14-bonnes-pratiques)

---

## 1. Vue d'ensemble

### Objectif
Implémenter un système de sécurité robuste combinant:
- **Authentification locale** avec JWT (utilisateurs internes)
- **Authentification déléguée** via OAuth2/Keycloak (SSO externe)
- **Gestion des rôles et permissions** granulaires

### Flux d'Authentification

```
┌─────────────┐     ┌──────────────┐     ┌─────────────┐
│   Client    │────>│  /api/auth   │────>│  JWT Token  │
│  (Frontend) │     │   /login     │     │  Généré     │
└─────────────┘     └──────────────┘     └─────────────┘
       │                                        │
       │            ┌──────────────┐            │
       └───────────>│  Endpoints   │<───────────┘
                    │  Protégés    │  (Header: Bearer Token)
                    └──────────────┘
```

---

## 2. Architecture de Sécurité

### Composants Principaux

```
src/main/java/org/tricol/supplierchain/
├── config/
│   └── SecurityConfig.java          # Configuration Spring Security + OAuth2
├── security/
│   ├── JwtService.java              # Génération/Validation JWT
│   └── JwtAuthenticationFilter.java # Filtre d'authentification
├── entity/
│   ├── UserApp.java                 # Utilisateur (implements UserDetails)
│   ├── RoleApp.java                 # Rôles
│   ├── Permission.java              # Permissions
│   ├── UserPermission.java          # Permissions personnalisées
│   └── RefreshToken.java            # Tokens de rafraîchissement
├── service/
│   └── impl/
│       ├── AuthServiceImpl.java     # Logique d'authentification
│       └── UserDetailsServiceImpl.java
└── controller/
    └── AuthController.java          # Endpoints d'authentification

src/test/java/org/tricol/supplierchain/
└── security/
    ├── AuthenticationSecurityTest.java      # Tests 1-2: Authentification
    └── ResourceAuthorizationSecurityTest.java # Tests 3-6: Autorisations
```

---

## 3. Prérequis et Dépendances

### ✅ Dépendances configurées dans `pom.xml`

```xml
<!-- Spring Security -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>

<!-- JWT (JJWT Library) -->
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.12.6</version>
</dependency>

<!-- OAuth2 Resource Server -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
</dependency>

<!-- OAuth2 Client (pour SSO avec Keycloak) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-oauth2-client</artifactId>
</dependency>

<!-- H2 Database pour les tests -->
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>test</scope>
</dependency>

<!-- Spring Security Test -->
<dependency>
    <groupId>org.springframework.security</groupId>
    <artifactId>spring-security-test</artifactId>
    <scope>test</scope>
</dependency>
```

---

## 4. Configuration application.properties

```properties
# JWT Configuration
jwt.secret=VG9wU2VjcmV0S2V5Rm9yVHJpY29sU3VwcGxpZXJDaGFpbkFwcGxpY2F0aW9uMjAyNlNlY3VyaXR5
jwt.expiration=86400000
jwt.refresh-expiration=604800000

# OAuth2 / Keycloak Configuration
app.security.oauth2.enabled=false  # true pour activer Keycloak

# Keycloak Resource Server
spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8080/realms/tricol
spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8080/realms/tricol/protocol/openid-connect/certs

# CORS Configuration
app.cors.allowed-origins=http://localhost:3000,http://localhost:4200
app.cors.allowed-methods=GET,POST,PUT,DELETE,OPTIONS
app.cors.allowed-headers=Authorization,Content-Type,X-Requested-With
```

---

## 5. Protection des Endpoints

Tous les contrôleurs sont protégés avec `@PreAuthorize`:

| Contrôleur | Endpoint | Permission Requise |
|------------|----------|-------------------|
| FournisseurController | POST /api/v1/fournisseurs | FOURNISSEUR_CREATE |
| FournisseurController | GET /api/v1/fournisseurs | FOURNISSEUR_READ |
| ProduitController | POST /api/v1/produits | PRODUIT_CREATE |
| ProduitController | GET /api/v1/produits | PRODUIT_READ |
| CommandeController | POST /api/v1/commandes | COMMANDE_CREATE |
| CommandeController | PUT /valider | COMMANDE_VALIDATE |
| CommandeController | PUT /reception | COMMANDE_RECEIVE |
| BonSortieController | POST /api/v1/bonSorties | BON_SORTIE_CREATE |
| BonSortieController | PUT /validation | BON_SORTIE_VALIDATE |
| StockController | GET /api/v1/stock | STOCK_READ |
| AdminController | GET /api/v1/admin/users | USER_MANAGE |

---

## 6. Matrice des Permissions

| Permission | ADMIN | RESP. ACHATS | MAGASINIER | CHEF ATELIER |
|------------|:-----:|:------------:|:----------:|:------------:|
| FOURNISSEUR_CREATE | ✓ | ✓ | ✗ | ✗ |
| FOURNISSEUR_READ | ✓ | ✓ | ✓ | ✗ |
| PRODUIT_CREATE | ✓ | ✓ | ✗ | ✗ |
| PRODUIT_READ | ✓ | ✓ | ✓ | ✓ |
| COMMANDE_CREATE | ✓ | ✓ | ✗ | ✗ |
| COMMANDE_RECEIVE | ✓ | ✗ | ✓ | ✗ |
| BON_SORTIE_CREATE | ✓ | ✗ | ✓ | ✓ |
| BON_SORTIE_VALIDATE | ✓ | ✗ | ✓ | ✗ |
| STOCK_READ | ✓ | ✓ | ✓ | ✓ |
| USER_MANAGE | ✓ | ✗ | ✗ | ✗ |

---

## 7. Tests de Sécurité Implémentés

### Fichiers de Tests Créés

```
src/test/java/org/tricol/supplierchain/security/
├── AuthenticationSecurityTest.java      # Tests d'authentification
└── ResourceAuthorizationSecurityTest.java # Tests d'autorisation
```

### Tests Requis (6 tests obligatoires)

#### Test 1: testGetAccessTokenFail
```java
@Test
void testGetAccessTokenFail() throws Exception {
    LoginRequestDTO loginRequest = new LoginRequestDTO();
    loginRequest.setUsername("wrong_user");
    loginRequest.setPassword("wrong_password");

    mockMvc.perform(post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isUnauthorized());
}
```

#### Test 2: testAccessTokenSuccess
```java
@Test
void testAccessTokenSuccess() throws Exception {
    LoginRequestDTO loginRequest = new LoginRequestDTO();
    loginRequest.setUsername("admin");
    loginRequest.setPassword("admin123");

    mockMvc.perform(post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(loginRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").exists())
            .andExpect(jsonPath("$.tokenType").value("Bearer"));
}
```

#### Test 3: testListProductWithPermissionRead
```java
@Test
@WithMockUser(authorities = {"PRODUIT_READ"})
void testListProductWithPermissionRead() throws Exception {
    mockMvc.perform(get("/api/v1/produits"))
            .andExpect(status().isOk());
}
```

#### Test 4: testProductWithPermissionRead
```java
@Test
@WithMockUser(authorities = {"PRODUIT_READ"})
void testProductWithPermissionRead() throws Exception {
    mockMvc.perform(get("/api/v1/produits/1"))
            .andExpect(result -> {
                int status = result.getResponse().getStatus();
                assert status == 200 || status == 404;
            });
}
```

#### Test 5: testAddProductWithPermissionWrite
```java
@Test
@WithMockUser(authorities = {"PRODUIT_CREATE"})
void testAddProductWithPermissionWrite() throws Exception {
    mockMvc.perform(post("/api/v1/produits")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(produitRequest)))
            .andExpect(result -> {
                assert result.getResponse().getStatus() != 403;
            });
}
```

#### Test 6: testAddProductWithPermissionRead
```java
@Test
@WithMockUser(authorities = {"PRODUIT_READ"})
void testAddProductWithPermissionRead() throws Exception {
    mockMvc.perform(post("/api/v1/produits")
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(produitRequest)))
            .andExpect(status().isForbidden());
}
```

### Exécution des Tests

```bash
# Exécuter tous les tests
mvn test

# Exécuter uniquement les tests de sécurité
mvn test -Dtest="*SecurityTest"

# Avec rapport de couverture
mvn test jacoco:report
```

---

## 8. Déploiement avec Docker

### docker-compose.yml

```yaml
version: '3.8'
services:
  app:
    build: .
    container_name: tricol-app
    ports:
      - "8089:8089"
    environment:
      - APP_SECURITY_OAUTH2_ENABLED=false
    depends_on:
      - db

  db:
    image: mysql:8.0
    container_name: tricol-mysql
    environment:
      - MYSQL_ROOT_PASSWORD=rootpassword
      - MYSQL_DATABASE=team_tricol_supplier_chain

  keycloak:
    image: quay.io/keycloak/keycloak:23.0
    container_name: tricol-keycloak
    command: start-dev
    environment:
      - KEYCLOAK_ADMIN=admin
      - KEYCLOAK_ADMIN_PASSWORD=admin
    ports:
      - "8080:8080"
```

### Commandes

```bash
# Démarrer l'infrastructure
docker-compose up -d

# Voir les logs
docker-compose logs -f app

# Arrêter
docker-compose down
```

---

## 9. Configuration Keycloak

### Étape 1: Créer le Realm
1. Accéder à http://localhost:8080
2. Se connecter avec admin/admin
3. Créer un nouveau Realm: `tricol`

### Étape 2: Créer le Client
1. Clients → Create
2. Client ID: `tricol-supplier-chain`
3. Access Type: `confidential`

### Étape 3: Créer les Rôles
Créer: ADMIN, RESPONSABLE_ACHATS, MAGASINIER, CHEF_ATELIER

### Étape 4: Mapper les Authorities
1. Client → Mappers → Create
2. Token Claim Name: `authorities`

---

## 📝 Checklist d'Implémentation

- [x] Dépendances Spring Security + JWT + OAuth2
- [x] Entités User, Role, Permission créées
- [x] Tables de sécurité (Liquibase)
- [x] JwtService implémenté
- [x] JwtAuthenticationFilter implémenté
- [x] SecurityConfig avec support dual JWT/OAuth2
- [x] Configuration CORS
- [x] AuthController avec login/register/refresh/logout
- [x] @PreAuthorize sur tous les endpoints
- [x] Tests de sécurité (6 tests requis)
- [x] Docker Compose avec Keycloak
- [x] H2 Database pour les tests
- [ ] Configuration Keycloak Realm (manuel)

---

**Auteur**: Équipe Tricol  
**Version**: 2.0  
**Date**: Janvier 2026
