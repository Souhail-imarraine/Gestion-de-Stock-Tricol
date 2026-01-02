package org.tricol.supplierchain.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.tricol.supplierchain.dto.request.LoginRequestDTO;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests d'authentification - Serveur d'Autorisation (Get Access Token API)
 *
 * Ces tests vérifient le comportement de l'API d'authentification
 * selon les spécifications de sécurité Tricol.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Tests d'Authentification - Serveur d'Autorisation")
class AuthenticationSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Test 1 : testGetAccessTokenFail
     *
     * Objectif : Vérifier que le serveur renvoie une erreur lorsque
     * des identifiants incorrects sont fournis.
     *
     * Scénario :
     * - Envoyer une requête avec un username ou password incorrect
     * - Vérifier le statut HTTP : 401 Unauthorized
     */
    @Test
    @DisplayName("Test 1: Échec d'authentification avec identifiants incorrects")
    void testGetAccessTokenFail() throws Exception {
        // Arrange - Préparer une requête avec des identifiants incorrects
        LoginRequestDTO loginRequest = new LoginRequestDTO();
        loginRequest.setUsername("wrong_user");
        loginRequest.setPassword("wrong_password");

        // Act & Assert
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized());
    }

    /**
     * Test 2 : testAccessTokenSuccess
     *
     * Objectif : Confirmer que l'API renvoie un token valide avec
     * des identifiants corrects.
     *
     * Scénario :
     * - Envoyer une requête avec des identifiants valides
     * - Vérifier le statut HTTP : 200 OK
     * - Vérifier la présence d'un JSON contenant :
     *   - access_token : jeton d'accès valide
     *   - token_type : "Bearer"
     *
     * Note: Ce test nécessite un utilisateur existant en base.
     * Il peut être configuré via @Sql ou un DataLoader de test.
     */
    @Test
    @DisplayName("Test 2: Succès d'authentification avec identifiants valides")
    void testAccessTokenSuccess() throws Exception {
        // Arrange - Préparer une requête avec des identifiants valides
        // Note: L'utilisateur "admin" doit exister en base (via 101-data-initializer.sql)
        LoginRequestDTO loginRequest = new LoginRequestDTO();
        loginRequest.setUsername("admin");
        loginRequest.setPassword("admin123");

        // Act & Assert
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.refreshToken").exists())
                .andExpect(jsonPath("$.username").value("admin"));
    }
}

