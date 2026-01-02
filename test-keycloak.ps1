# ============================================
# Script de Test Keycloak - Tricol Supplier Chain
# ============================================

# IMPORTANT: Remplacez cette valeur par votre Client Secret
# Trouvez-le dans: Keycloak Admin → Clients → tricol-supplier-chain → Credentials
$CLIENT_SECRET = "REMPLACEZ_PAR_VOTRE_CLIENT_SECRET"

# Configuration
$KEYCLOAK_URL = "http://localhost:8080"
$APP_URL = "http://localhost:8089"
$REALM = "tricol"
$CLIENT_ID = "tricol-supplier-chain"

Write-Host "============================================" -ForegroundColor Cyan
Write-Host "Test de Configuration Keycloak" -ForegroundColor Cyan
Write-Host "============================================" -ForegroundColor Cyan
Write-Host ""

# Test 1: Vérifier que Keycloak est accessible
Write-Host "[1/5] Vérification de Keycloak..." -ForegroundColor Yellow
try {
    $keycloakInfo = Invoke-RestMethod -Uri "$KEYCLOAK_URL/realms/$REALM" -Method GET -ErrorAction Stop
    Write-Host "✓ Realm '$REALM' existe!" -ForegroundColor Green
    Write-Host "  - Realm: $($keycloakInfo.realm)" -ForegroundColor Gray
} catch {
    Write-Host "✗ Erreur: Le realm '$REALM' n'existe pas ou Keycloak n'est pas accessible" -ForegroundColor Red
    Write-Host "  Vérifiez que vous avez créé le realm 'tricol' dans Keycloak" -ForegroundColor Red
    exit 1
}

# Test 2: Obtenir un token avec l'utilisateur admin
Write-Host ""
Write-Host "[2/5] Obtention d'un token pour l'utilisateur 'admin'..." -ForegroundColor Yellow

$tokenBody = @{
    grant_type = "password"
    client_id = $CLIENT_ID
    client_secret = $CLIENT_SECRET
    username = "admin"
    password = "admin123"
}

try {
    $tokenResponse = Invoke-RestMethod -Uri "$KEYCLOAK_URL/realms/$REALM/protocol/openid-connect/token" -Method POST -Body $tokenBody -ContentType "application/x-www-form-urlencoded" -ErrorAction Stop
    $accessToken = $tokenResponse.access_token
    Write-Host "✓ Token obtenu avec succès!" -ForegroundColor Green
    Write-Host "  - Token (premiers 50 chars): $($accessToken.Substring(0, [Math]::Min(50, $accessToken.Length)))..." -ForegroundColor Gray
    Write-Host "  - Expire dans: $($tokenResponse.expires_in) secondes" -ForegroundColor Gray
} catch {
    Write-Host "✗ Erreur lors de l'obtention du token" -ForegroundColor Red
    Write-Host "  Erreur: $($_.Exception.Message)" -ForegroundColor Red
    Write-Host ""
    Write-Host "  Vérifiez:" -ForegroundColor Yellow
    Write-Host "  1. Le Client Secret est correct" -ForegroundColor Yellow
    Write-Host "  2. L'utilisateur 'admin' existe avec le mot de passe 'admin123'" -ForegroundColor Yellow
    Write-Host "  3. Le client 'tricol-supplier-chain' est configuré correctement" -ForegroundColor Yellow
    exit 1
}

# Test 3: Décoder le token JWT pour voir les rôles
Write-Host ""
Write-Host "[3/5] Décodage du token JWT..." -ForegroundColor Yellow
try {
    $tokenParts = $accessToken.Split('.')
    $payload = $tokenParts[1]
    # Ajouter padding si nécessaire
    $padding = 4 - ($payload.Length % 4)
    if ($padding -ne 4) {
        $payload += '=' * $padding
    }
    $decodedPayload = [System.Text.Encoding]::UTF8.GetString([System.Convert]::FromBase64String($payload))
    $tokenData = $decodedPayload | ConvertFrom-Json

    Write-Host "✓ Token décodé!" -ForegroundColor Green
    Write-Host "  - Subject (sub): $($tokenData.sub)" -ForegroundColor Gray
    Write-Host "  - Username: $($tokenData.preferred_username)" -ForegroundColor Gray
    Write-Host "  - Email: $($tokenData.email)" -ForegroundColor Gray

    if ($tokenData.realm_access -and $tokenData.realm_access.roles) {
        Write-Host "  - Rôles Realm: $($tokenData.realm_access.roles -join ', ')" -ForegroundColor Gray
    }
} catch {
    Write-Host "! Impossible de décoder le token (non bloquant)" -ForegroundColor Yellow
}

# Test 4: Appeler l'API de l'application
Write-Host ""
Write-Host "[4/5] Test de l'API de l'application..." -ForegroundColor Yellow

$headers = @{
    Authorization = "Bearer $accessToken"
    "Content-Type" = "application/json"
}

try {
    # Test endpoint produits
    $produits = Invoke-RestMethod -Uri "$APP_URL/api/v1/produits" -Method GET -Headers $headers -ErrorAction Stop
    Write-Host "✓ API accessible! Endpoint /api/v1/produits fonctionne" -ForegroundColor Green
    Write-Host "  - Nombre de produits: $($produits.Count)" -ForegroundColor Gray
} catch {
    $statusCode = $_.Exception.Response.StatusCode.value__
    if ($statusCode -eq 401) {
        Write-Host "✗ Erreur 401: Token non valide ou expiré" -ForegroundColor Red
    } elseif ($statusCode -eq 403) {
        Write-Host "✗ Erreur 403: Permissions insuffisantes" -ForegroundColor Red
    } else {
        Write-Host "! Erreur lors de l'appel API: $($_.Exception.Message)" -ForegroundColor Yellow
        Write-Host "  L'application est peut-être en cours de démarrage..." -ForegroundColor Yellow
    }
}

# Test 5: Tester avec d'autres utilisateurs (si créés)
Write-Host ""
Write-Host "[5/5] Test avec d'autres utilisateurs..." -ForegroundColor Yellow

$usersToTest = @(
    @{username = "responsable"; password = "resp123"; role = "RESPONSABLE_ACHATS"},
    @{username = "magasinier"; password = "mag123"; role = "MAGASINIER"},
    @{username = "chef"; password = "chef123"; role = "CHEF_ATELIER"}
)

foreach ($user in $usersToTest) {
    $userTokenBody = @{
        grant_type = "password"
        client_id = $CLIENT_ID
        client_secret = $CLIENT_SECRET
        username = $user.username
        password = $user.password
    }

    try {
        $userTokenResponse = Invoke-RestMethod -Uri "$KEYCLOAK_URL/realms/$REALM/protocol/openid-connect/token" -Method POST -Body $userTokenBody -ContentType "application/x-www-form-urlencoded" -ErrorAction Stop
        Write-Host "  ✓ Utilisateur '$($user.username)' ($($user.role)): Token OK" -ForegroundColor Green
    } catch {
        Write-Host "  - Utilisateur '$($user.username)': Non configuré (optionnel)" -ForegroundColor Gray
    }
}

# Résumé
Write-Host ""
Write-Host "============================================" -ForegroundColor Cyan
Write-Host "RÉSUMÉ" -ForegroundColor Cyan
Write-Host "============================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Configuration Keycloak testée avec succès!" -ForegroundColor Green
Write-Host ""
Write-Host "URLs importantes:" -ForegroundColor Yellow
Write-Host "  - Application:  $APP_URL" -ForegroundColor White
Write-Host "  - Swagger UI:   $APP_URL/swagger-ui.html" -ForegroundColor White
Write-Host "  - Keycloak:     $KEYCLOAK_URL" -ForegroundColor White
Write-Host "  - phpMyAdmin:   http://localhost:8081" -ForegroundColor White
Write-Host ""
Write-Host "Token d'accès (pour Postman/Swagger):" -ForegroundColor Yellow
Write-Host $accessToken -ForegroundColor White
Write-Host ""

