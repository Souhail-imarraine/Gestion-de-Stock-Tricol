# Guide de Configuration Keycloak - Étapes Manuelles

## Accès à Keycloak Admin Console

1. Ouvrez votre navigateur : **http://localhost:8080**
2. Connectez-vous :
   - Username : `admin`
   - Password : `admin`

---

## Étape 1 : Créer le Realm "tricol"

1. Cliquez sur le menu déroulant **"master"** en haut à gauche
2. Cliquez sur **"Create Realm"**
3. Remplissez :
   - **Realm name** : `tricol`
4. Cliquez sur **"Create"**

---

## Étape 2 : Créer le Client "tricol-supplier-chain"

1. Dans le menu gauche, cliquez sur **"Clients"**
2. Cliquez sur **"Create client"**
3. **General Settings** :
   - **Client ID** : `tricol-supplier-chain`
   - **Name** : `Tricol Supplier Chain Application`
   - Cliquez **"Next"**
4. **Capability config** :
   - **Client authentication** : **ON**
   - **Authorization** : OFF
   - **Authentication flow** : cochez **Standard flow** et **Direct access grants**
   - Cliquez **"Next"**
5. **Login settings** :
   - **Valid redirect URIs** : `http://localhost:8089/*`
   - **Web origins** : `http://localhost:8089`
   - Cliquez **"Save"**

---

## Étape 3 : Créer les Rôles

1. Dans le menu gauche, cliquez sur **"Realm roles"**
2. Cliquez sur **"Create role"** et créez ces 4 rôles :

| Role Name | Description |
|-----------|-------------|
| `ADMIN` | Administrateur système |
| `RESPONSABLE_ACHATS` | Responsable des achats |
| `MAGASINIER` | Magasinier |
| `CHEF_ATELIER` | Chef d'atelier |

---

## Étape 4 : Créer un Utilisateur Admin

1. Dans le menu gauche, cliquez sur **"Users"**
2. Cliquez sur **"Add user"**
3. Remplissez :
   - **Username** : `admin`
   - **Email** : `admin@tricol.com`
   - **First name** : `Admin`
   - **Last name** : `Tricol`
   - **Email verified** : ON
4. Cliquez **"Create"**

### Définir le mot de passe :
1. Cliquez sur l'onglet **"Credentials"**
2. Cliquez sur **"Set password"**
3. Remplissez :
   - **Password** : `admin123`
   - **Password confirmation** : `admin123`
   - **Temporary** : **OFF**
4. Cliquez **"Save"**

### Assigner le rôle ADMIN :
1. Cliquez sur l'onglet **"Role mapping"**
2. Cliquez sur **"Assign role"**
3. Sélectionnez **"ADMIN"**
4. Cliquez **"Assign"**

---

## Étape 5 : Créer d'autres utilisateurs (optionnel)

Répétez l'étape 4 pour créer d'autres utilisateurs avec différents rôles :

| Username | Password | Role |
|----------|----------|------|
| `responsable` | `resp123` | RESPONSABLE_ACHATS |
| `magasinier` | `mag123` | MAGASINIER |
| `chef` | `chef123` | CHEF_ATELIER |

---

## Étape 6 : Obtenir un Token (Test)

Utilisez cette commande curl ou Postman pour tester :

```bash
curl -X POST "http://localhost:8080/realms/tricol/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password" \
  -d "client_id=tricol-supplier-chain" \
  -d "client_secret=VOTRE_CLIENT_SECRET" \
  -d "username=admin" \
  -d "password=admin123"
```

**Note** : Récupérez le client_secret dans :
Clients → tricol-supplier-chain → Credentials → Client secret

---

## Étape 7 : Redémarrer l'application

```cmd
docker-compose up --build -d
```

---

## URLs Finales

| Service | URL |
|---------|-----|
| Application | http://localhost:8089 |
| Swagger UI | http://localhost:8089/swagger-ui.html |
| Keycloak | http://localhost:8080 |
| phpMyAdmin | http://localhost:8081 |

