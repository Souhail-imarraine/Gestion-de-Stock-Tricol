package org.tricol.supplierchain.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.tricol.supplierchain.dto.request.ProduitRequestDTO;
import org.tricol.supplierchain.entity.Produit;
import org.tricol.supplierchain.repository.ProduitRepository;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Resource Authorization Tests - Product API")
class ResourceAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProduitRepository produitRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private Produit testProduct;

    @BeforeEach
    void setUp() {
        testProduct = Produit.builder()
                .reference("TEST001")
                .nom("Test Product")
                .description("Test Description")
                .categorie("Test Category")
                .stockActuel(BigDecimal.valueOf(100))
                .pointCommande(BigDecimal.valueOf(10))
                .uniteMesure("Unité")
                .build();
        testProduct = produitRepository.save(testProduct);
    }

    @Test
    @DisplayName("Test 3: List Products with READ Permission - Success")
    @WithMockUser(authorities = {"PRODUIT_READ"})
    void testListProductWithPermissionRead() throws Exception {
        mockMvc.perform(get("/api/v1/produits")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Test 4: Get Product by ID with READ Permission - Success")
    @WithMockUser(authorities = {"PRODUIT_READ"})
    void testProductWithPermissionRead() throws Exception {
        mockMvc.perform(get("/api/v1/produits/" + testProduct.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reference").value("TEST001"))
                .andExpect(jsonPath("$.nom").value("Test Product"));
    }

    @Test
    @DisplayName("Test 5: Add Product with WRITE Permission - Success")
    @WithMockUser(authorities = {"PRODUIT_CREATE"})
    void testAddProductWithPermissionWrite() throws Exception {
        ProduitRequestDTO newProduct = new ProduitRequestDTO();
        newProduct.setReference("NEW001");
        newProduct.setNom("New Product");
        newProduct.setDescription("New Description");
        newProduct.setCategorie("New Category");
        newProduct.setStockActuel(BigDecimal.valueOf(50));
        newProduct.setPointCommande(BigDecimal.valueOf(5));
        newProduct.setUniteMesure("Unité");

        mockMvc.perform(post("/api/v1/produits")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newProduct)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").value("NEW001"));
    }

    @Test
    @DisplayName("Test 6: Add Product with READ Permission Only - Forbidden")
    @WithMockUser(authorities = {"PRODUIT_READ"})
    void testAddProductWithPermissionRead() throws Exception {
        ProduitRequestDTO newProduct = new ProduitRequestDTO();
        newProduct.setReference("FAIL001");
        newProduct.setNom("Fail Product");
        newProduct.setDescription("Should Fail");
        newProduct.setCategorie("Test");
        newProduct.setStockActuel(BigDecimal.valueOf(10));
        newProduct.setPointCommande(BigDecimal.valueOf(2));
        newProduct.setUniteMesure("Unité");

        mockMvc.perform(post("/api/v1/produits")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newProduct)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    @DisplayName("Test 7: Access Product without Authentication - Unauthorized")
    void testAccessProductWithoutAuth() throws Exception {
        mockMvc.perform(get("/api/v1/produits")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Test 8: Update Product with UPDATE Permission - Success")
    @WithMockUser(authorities = {"PRODUIT_UPDATE"})
    void testUpdateProductWithPermission() throws Exception {
        ProduitRequestDTO updateProduct = new ProduitRequestDTO();
        updateProduct.setReference("TEST001");
        updateProduct.setNom("Updated Product");
        updateProduct.setDescription("Updated Description");
        updateProduct.setCategorie("Updated Category");
        updateProduct.setStockActuel(BigDecimal.valueOf(200));
        updateProduct.setPointCommande(BigDecimal.valueOf(20));
        updateProduct.setUniteMesure("Unité");

        mockMvc.perform(put("/api/v1/produits/" + testProduct.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateProduct)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Test 9: Delete Product without Permission - Forbidden")
    @WithMockUser(authorities = {"PRODUIT_READ"})
    void testDeleteProductWithoutPermission() throws Exception {
        mockMvc.perform(delete("/api/v1/produits/" + testProduct.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }
}
