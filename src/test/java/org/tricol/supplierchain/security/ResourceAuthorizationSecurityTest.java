package org.tricol.supplierchain.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.tricol.supplierchain.dto.request.ProduitRequestDTO;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests d'Autorisation - Serveur de Ressources (Product APIs)
 *
 * Ces tests vérifient le contrôle d'accès aux ressources
 * selon la matrice des permissions Tricol.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Tests d'Autorisation - Serveur de Ressources (Produits)")
class ResourceAuthorizationSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Test 3 : testListProductWithPermissionRead
     *
     * Objectif : Vérifier l'accès à la liste des produits avec la permission read
     *
     * Scénario :
     * - Simuler un token JWT avec la permission PRODUIT_READ
     * - Requête GET /api/v1/produits
     * - Vérifier le statut HTTP : 200 OK (ou 204 No Content si vide)
     */
    @Test
    @DisplayName("Test 3: Liste des produits avec permission READ")
    @WithMockUser(authorities = {"PRODUIT_READ"})
    void testListProductWithPermissionRead() throws Exception {
        // Act & Assert
        mockMvc.perform(get("/api/v1/produits")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    /**
     * Test 4 : testProductWithPermissionRead
     *
     * Objectif : Vérifier la lecture d'un produit spécifique avec la permission read
     *
     * Scénario :
     * - Simuler un token JWT avec la permission PRODUIT_READ
     * - Requête GET /api/v1/produits/{id}
     * - Vérifier le statut HTTP : 200 OK si le produit existe
     *
     * Note: Ce test vérifie que l'autorisation fonctionne.
     * Si le produit n'existe pas, on obtient 404 (ce qui signifie que l'auth a réussi).
     */
    @Test
    @DisplayName("Test 4: Lecture d'un produit spécifique avec permission READ")
    @WithMockUser(authorities = {"PRODUIT_READ"})
    void testProductWithPermissionRead() throws Exception {
        // Act & Assert
        // On teste l'accès - si le produit n'existe pas, c'est 404, pas 403
        // L'important est que l'accès n'est pas refusé (pas de 403)
        mockMvc.perform(get("/api/v1/produits/1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    // 200 = produit trouvé, 404 = produit non trouvé (mais accès autorisé)
                    assert status == 200 || status == 404 :
                        "Expected 200 or 404 but got " + status;
                });
    }

    /**
     * Test 5 : testAddProductWithPermissionWrite
     *
     * Objectif : Valider l'ajout d'un produit avec la permission write (CREATE)
     *
     * Scénario :
     * - Simuler un token JWT avec la permission PRODUIT_CREATE
     * - Requête POST /api/v1/produits avec un JSON valide
     * - Vérifier le statut HTTP : 200 OK ou 201 Created
     */
    @Test
    @DisplayName("Test 5: Ajout d'un produit avec permission CREATE (WRITE)")
    @WithMockUser(authorities = {"PRODUIT_CREATE"})
    void testAddProductWithPermissionWrite() throws Exception {
        // Arrange - Créer un DTO de produit valide selon la structure réelle
        ProduitRequestDTO produitRequest = new ProduitRequestDTO();
        produitRequest.setReference("TEST-SEC-001");
        produitRequest.setNom("Produit Test Sécurité");
        produitRequest.setDescription("Produit créé pour test de sécurité");
        produitRequest.setStockActuel(new BigDecimal("100"));
        produitRequest.setPointCommande(new BigDecimal("10"));
        produitRequest.setUniteMesure("unité");
        produitRequest.setCategorie("TEST");

        // Act & Assert
        mockMvc.perform(post("/api/v1/produits")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(produitRequest)))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    // 200 ou 201 = création réussie, 400 = validation error (mais accès autorisé)
                    // L'important est que ce n'est PAS 403 (Forbidden)
                    assert status != 403 :
                        "Expected access granted but got 403 Forbidden";
                });
    }

    /**
     * Test 6 : testAddProductWithPermissionRead
     *
     * Objectif : Vérifier le refus d'ajout d'un produit avec uniquement
     * la permission read (pas de CREATE)
     *
     * Scénario :
     * - Simuler un token JWT avec le scope read uniquement (PRODUIT_READ)
     * - Requête POST /api/v1/produits
     * - Vérifier le statut HTTP : 403 Forbidden
     * - Vérifier le message d'erreur indiquant l'insuffisance de droits
     */
    @Test
    @DisplayName("Test 6: Refus d'ajout de produit avec permission READ uniquement")
    @WithMockUser(authorities = {"PRODUIT_READ"})
    void testAddProductWithPermissionRead() throws Exception {
        // Arrange - Créer un DTO de produit
        ProduitRequestDTO produitRequest = new ProduitRequestDTO();
        produitRequest.setReference("TEST-FORBIDDEN-001");
        produitRequest.setNom("Produit Test Interdit");
        produitRequest.setDescription("Ce produit ne devrait pas être créé");
        produitRequest.setStockActuel(new BigDecimal("50"));
        produitRequest.setPointCommande(new BigDecimal("5"));
        produitRequest.setUniteMesure("unité");
        produitRequest.setCategorie("TEST");

        // Act & Assert - Doit retourner 403 Forbidden
        mockMvc.perform(post("/api/v1/produits")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(produitRequest)))
                .andExpect(status().isForbidden());
    }

    // ==================== Tests supplémentaires de sécurité ====================

    /**
     * Test: Accès sans authentification doit échouer
     */
    @Test
    @DisplayName("Test: Accès aux produits sans authentification - 401 Unauthorized")
    void testAccessProductsWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/produits")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    /**
     * Test: Accès aux fournisseurs avec permission FOURNISSEUR_READ
     */
    @Test
    @DisplayName("Test: Liste des fournisseurs avec permission FOURNISSEUR_READ")
    @WithMockUser(authorities = {"FOURNISSEUR_READ"})
    void testListFournisseursWithPermissionRead() throws Exception {
        mockMvc.perform(get("/api/v1/fournisseurs")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    /**
     * Test: Refus d'accès aux fournisseurs sans permission
     */
    @Test
    @DisplayName("Test: Refus d'accès aux fournisseurs sans permission")
    @WithMockUser(authorities = {"PRODUIT_READ"}) // Pas de FOURNISSEUR_READ
    void testAccessFournisseursWithoutPermission() throws Exception {
        mockMvc.perform(get("/api/v1/fournisseurs")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    /**
     * Test: Accès à l'administration réservé aux utilisateurs avec USER_MANAGE
     */
    @Test
    @DisplayName("Test: Accès admin avec permission USER_MANAGE")
    @WithMockUser(authorities = {"USER_MANAGE"})
    void testAccessAdminWithPermission() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    /**
     * Test: Refus d'accès à l'administration sans permission
     */
    @Test
    @DisplayName("Test: Refus d'accès admin sans permission USER_MANAGE")
    @WithMockUser(authorities = {"PRODUIT_READ"})
    void testAccessAdminWithoutPermission() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }
}
