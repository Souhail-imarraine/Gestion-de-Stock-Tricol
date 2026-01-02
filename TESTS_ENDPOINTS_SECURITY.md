# Guide de Test des Endpoints et Sécurité - Tricol Supplier Chain

## 🧪 Tests d'Authentification

### 1. Test d'Inscription (Register)

**Endpoint:** `POST /api/v1/auth/register`

#### Test Positif
```json
{
  "username": "testuser",
  "email": "test@example.com",
  "password": "password123",
  "firstName": "Test",
  "lastName": "User"
}
```

**Réponse attendue:** `200 OK`
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 86400000
}
```

#### Tests Négatifs

**Username trop court:**
```json
{
  "username": "ab",
  "email": "test@example.com",
  "password": "password123"
}
```
**Réponse attendue:** `400 Bad Request`

**Email invalide:**
```json
{
  "username": "testuser",
  "email": "invalid-email",
  "password": "password123"
}
```
**Réponse attendue:** `400 Bad Request`

**Mot de passe trop court:**
```json
{
  "username": "testuser",
  "email": "test@example.com",
  "password": "123"
}
```
**Réponse attendue:** `400 Bad Request`

**Champs manquants:**
```json
{
  "username": "testuser"
}
```
**Réponse attendue:** `400 Bad Request`

### 2. Test de Connexion (Login)

**Endpoint:** `POST /api/v1/auth/login`

#### Test Positif
```json
{
  "username": "testuser",
  "password": "password123"
}
```

**Réponse attendue:** `200 OK`
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 86400000
}
```

#### Tests Négatifs

**Identifiants incorrects:**
```json
{
  "username": "wronguser",
  "password": "wrongpassword"
}
```
**Réponse attendue:** `401 Unauthorized`

**Champs manquants:**
```json
{
  "username": "testuser"
}
```
**Réponse attendue:** `400 Bad Request`

### 3. Test de Rafraîchissement de Token

**Endpoint:** `POST /api/v1/auth/refresh-token`

#### Test Positif
```json
{
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

**Réponse attendue:** `200 OK`
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 86400000
}
```

#### Test Négatif
```json
{
  "refreshToken": "invalid-token"
}
```
**Réponse attendue:** `401 Unauthorized`

### 4. Test de Déconnexion (Logout)

**Endpoint:** `POST /api/v1/auth/logout`

#### Test Positif
**Headers:**
```
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

**Réponse attendue:** `200 OK`

#### Tests Négatifs

**Sans token:**
**Réponse attendue:** `401 Unauthorized`

**Token invalide:**
```
Authorization: Bearer invalid-token
```
**Réponse attendue:** `401 Unauthorized`

## 🔐 Tests de Sécurité

### 1. Test d'Accès sans Authentification

**Endpoints protégés à tester:**
- `GET /api/v1/users`
- `POST /api/v1/products`
- `PUT /api/v1/orders/{id}`
- `DELETE /api/v1/suppliers/{id}`

**Sans header Authorization:**
**Réponse attendue:** `401 Unauthorized`

### 2. Test d'Autorisation par Rôle

#### ADMIN - Accès complet
```
Authorization: Bearer [token-admin]
```

**Tests à effectuer:**
- ✅ `GET /api/v1/users` - Lecture utilisateurs
- ✅ `POST /api/v1/users` - Création utilisateurs
- ✅ `DELETE /api/v1/users/{id}` - Suppression utilisateurs
- ✅ `GET /api/v1/products` - Lecture produits
- ✅ `POST /api/v1/products` - Création produits

#### RESPONSABLE_ACHATS - Accès limité
```
Authorization: Bearer [token-responsable-achats]
```

**Tests à effectuer:**
- ✅ `GET /api/v1/suppliers` - Lecture fournisseurs
- ✅ `POST /api/v1/orders` - Création commandes
- ❌ `DELETE /api/v1/users/{id}` - **403 Forbidden**
- ❌ `POST /api/v1/users` - **403 Forbidden**

#### MAGASINIER - Accès stock uniquement
```
Authorization: Bearer [token-magasinier]
```

**Tests à effectuer:**
- ✅ `GET /api/v1/stock` - Lecture stock
- ✅ `PUT /api/v1/stock/{id}` - Mise à jour stock
- ❌ `POST /api/v1/suppliers` - **403 Forbidden**
- ❌ `DELETE /api/v1/products/{id}` - **403 Forbidden**

#### CHEF_ATELIER - Accès production
```
Authorization: Bearer [token-chef-atelier]
```

**Tests à effectuer:**
- ✅ `GET /api/v1/production` - Lecture production
- ✅ `POST /api/v1/production/orders` - Création ordres production
- ❌ `GET /api/v1/users` - **403 Forbidden**
- ❌ `POST /api/v1/suppliers` - **403 Forbidden**

### 3. Test de Validation JWT

#### Token Expiré
```
Authorization: Bearer [expired-token]
```
**Réponse attendue:** `401 Unauthorized`

#### Token Malformé
```
Authorization: Bearer invalid.jwt.token
```
**Réponse attendue:** `401 Unauthorized`

#### Token avec Signature Invalide
```
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ0ZXN0In0.invalid-signature
```
**Réponse attendue:** `401 Unauthorized`

### 4. Tests de Sécurité Avancés

#### Test d'Injection SQL
**Endpoint:** `POST /api/v1/auth/login`
```json
{
  "username": "admin'; DROP TABLE users; --",
  "password": "password"
}
```
**Réponse attendue:** `401 Unauthorized` (pas d'injection)

#### Test XSS
**Endpoint:** `POST /api/v1/auth/register`
```json
{
  "username": "<script>alert('xss')</script>",
  "email": "test@example.com",
  "password": "password123"
}
```
**Réponse attendue:** Données échappées ou rejetées

#### Test de Force Brute
**Endpoint:** `POST /api/v1/auth/login`

Effectuer 10 tentatives rapides avec des mots de passe incorrects:
```json
{
  "username": "testuser",
  "password": "wrong1"
}
```

**Réponse attendue après plusieurs tentatives:** `429 Too Many Requests` (si rate limiting implémenté)

### 5. Tests CORS

**Headers à tester:**
```
Origin: http://localhost:3000
Access-Control-Request-Method: POST
Access-Control-Request-Headers: Content-Type, Authorization
```

**Réponse attendue:**
```
Access-Control-Allow-Origin: http://localhost:3000
Access-Control-Allow-Methods: GET, POST, PUT, DELETE
Access-Control-Allow-Headers: Content-Type, Authorization
```

### 6. Tests de Performance et Sécurité

#### Test de Charge
- Envoyer 100 requêtes simultanées sur `/api/v1/auth/login`
- Vérifier que le serveur reste stable
- Temps de réponse < 2 secondes

#### Test de Mémoire
- Envoyer des payloads très volumineux
- Vérifier la limitation de taille des requêtes

## 📋 Checklist de Tests

### Tests Fonctionnels
- [ ] Inscription utilisateur valide
- [ ] Inscription avec données invalides
- [ ] Connexion avec identifiants corrects
- [ ] Connexion avec identifiants incorrects
- [ ] Rafraîchissement de token valide
- [ ] Rafraîchissement avec token invalide
- [ ] Déconnexion réussie
- [ ] Déconnexion sans token

### Tests de Sécurité
- [ ] Accès sans authentification
- [ ] Autorisation par rôle ADMIN
- [ ] Autorisation par rôle RESPONSABLE_ACHATS
- [ ] Autorisation par rôle MAGASINIER
- [ ] Autorisation par rôle CHEF_ATELIER
- [ ] Token JWT expiré
- [ ] Token JWT malformé
- [ ] Protection contre injection SQL
- [ ] Protection contre XSS
- [ ] Rate limiting (si implémenté)
- [ ] Headers CORS
- [ ] Validation des données d'entrée

### Tests de Performance
- [ ] Temps de réponse < 2s
- [ ] Gestion de charge
- [ ] Limitation taille requêtes

## 🛠️ Outils de Test Recommandés

1. **Postman** - Tests manuels et automatisés
2. **curl** - Tests en ligne de commande
3. **JMeter** - Tests de performance
4. **OWASP ZAP** - Tests de sécurité
5. **Burp Suite** - Tests de pénétration

## 📝 Commandes curl Utiles

### Inscription
```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","email":"test@example.com","password":"password123"}'
```

### Connexion
```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"password123"}'
```

### Accès endpoint protégé
```bash
curl -X GET http://localhost:8080/api/v1/protected-endpoint \
  -H "Authorization: Bearer YOUR_TOKEN_HERE"
```

### Déconnexion
```bash
curl -X POST http://localhost:8080/api/v1/auth/logout \
  -H "Authorization: Bearer YOUR_TOKEN_HERE"
```