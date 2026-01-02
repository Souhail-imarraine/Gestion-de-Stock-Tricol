package org.tricol.supplierchain.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Configuration OAuth2/Keycloak
 * Activée uniquement quand app.security.oauth2.enabled=true
 */
@Configuration
@ConditionalOnProperty(name = "app.security.oauth2.enabled", havingValue = "true")
public class KeycloakConfig {

    @Value("${keycloak.auth-server-url}")
    private String keycloakServerUrl;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${keycloak.resource}")
    private String clientId;

    /**
     * Décodeur JWT pour valider les tokens Keycloak
     */
    @Bean
    public JwtDecoder jwtDecoder() {
        String jwkSetUri = keycloakServerUrl + "/realms/" + realm + "/protocol/openid-connect/certs";
        return NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
    }

    /**
     * Convertisseur pour extraire les rôles et permissions depuis le token Keycloak
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakGrantedAuthoritiesConverter(clientId));
        return converter;
    }

    /**
     * Convertisseur personnalisé pour extraire les authorities depuis Keycloak
     * Extrait les rôles de realm_access et resource_access
     */
    public static class KeycloakGrantedAuthoritiesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

        private final String clientId;

        public KeycloakGrantedAuthoritiesConverter(String clientId) {
            this.clientId = clientId;
        }

        @Override
        public Collection<GrantedAuthority> convert(Jwt jwt) {
            Set<GrantedAuthority> authorities = new HashSet<>();

            // Extraire les rôles du realm (realm_access.roles)
            Map<String, Object> realmAccess = jwt.getClaim("realm_access");
            if (realmAccess != null) {
                List<String> realmRoles = (List<String>) realmAccess.get("roles");
                if (realmRoles != null) {
                    realmRoles.forEach(role -> {
                        // Ajouter le rôle avec préfixe ROLE_
                        authorities.add(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()));
                        // Mapper les rôles Keycloak vers les permissions de l'application
                        authorities.addAll(mapRoleToPermissions(role));
                    });
                }
            }

            // Extraire les rôles du client (resource_access.{client}.roles)
            Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
            if (resourceAccess != null && resourceAccess.containsKey(clientId)) {
                Map<String, Object> clientAccess = (Map<String, Object>) resourceAccess.get(clientId);
                List<String> clientRoles = (List<String>) clientAccess.get("roles");
                if (clientRoles != null) {
                    clientRoles.forEach(role -> {
                        authorities.add(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()));
                        authorities.addAll(mapRoleToPermissions(role));
                    });
                }
            }

            // Extraire les permissions personnalisées (si présentes dans le token)
            List<String> permissions = jwt.getClaim("permissions");
            if (permissions != null) {
                permissions.forEach(permission ->
                    authorities.add(new SimpleGrantedAuthority(permission))
                );
            }

            return authorities;
        }

        /**
         * Mapper les rôles Keycloak vers les permissions de l'application
         * Selon la matrice des permissions Tricol
         */
        private Set<GrantedAuthority> mapRoleToPermissions(String role) {
            Set<GrantedAuthority> permissions = new HashSet<>();

            switch (role.toUpperCase()) {
                case "ADMIN":
                    // Admin a toutes les permissions
                    permissions.addAll(getAllPermissions());
                    break;

                case "RESPONSABLE_ACHATS":
                    permissions.add(new SimpleGrantedAuthority("FOURNISSEUR_CREATE"));
                    permissions.add(new SimpleGrantedAuthority("FOURNISSEUR_UPDATE"));
                    permissions.add(new SimpleGrantedAuthority("FOURNISSEUR_DELETE"));
                    permissions.add(new SimpleGrantedAuthority("FOURNISSEUR_READ"));
                    permissions.add(new SimpleGrantedAuthority("PRODUIT_CREATE"));
                    permissions.add(new SimpleGrantedAuthority("PRODUIT_UPDATE"));
                    permissions.add(new SimpleGrantedAuthority("PRODUIT_DELETE"));
                    permissions.add(new SimpleGrantedAuthority("PRODUIT_READ"));
                    permissions.add(new SimpleGrantedAuthority("PRODUIT_CONFIGURE_SEUIL"));
                    permissions.add(new SimpleGrantedAuthority("COMMANDE_CREATE"));
                    permissions.add(new SimpleGrantedAuthority("COMMANDE_UPDATE"));
                    permissions.add(new SimpleGrantedAuthority("COMMANDE_VALIDATE"));
                    permissions.add(new SimpleGrantedAuthority("COMMANDE_CANCEL"));
                    permissions.add(new SimpleGrantedAuthority("COMMANDE_READ"));
                    permissions.add(new SimpleGrantedAuthority("STOCK_READ"));
                    permissions.add(new SimpleGrantedAuthority("STOCK_VALORISATION_FIFO"));
                    permissions.add(new SimpleGrantedAuthority("STOCK_HISTORIQUE"));
                    permissions.add(new SimpleGrantedAuthority("BON_SORTIE_READ"));
                    break;

                case "MAGASINIER":
                    permissions.add(new SimpleGrantedAuthority("FOURNISSEUR_READ"));
                    permissions.add(new SimpleGrantedAuthority("PRODUIT_READ"));
                    permissions.add(new SimpleGrantedAuthority("COMMANDE_RECEIVE"));
                    permissions.add(new SimpleGrantedAuthority("COMMANDE_READ"));
                    permissions.add(new SimpleGrantedAuthority("STOCK_READ"));
                    permissions.add(new SimpleGrantedAuthority("STOCK_VALORISATION_FIFO"));
                    permissions.add(new SimpleGrantedAuthority("STOCK_HISTORIQUE"));
                    permissions.add(new SimpleGrantedAuthority("BON_SORTIE_CREATE"));
                    permissions.add(new SimpleGrantedAuthority("BON_SORTIE_VALIDATE"));
                    permissions.add(new SimpleGrantedAuthority("BON_SORTIE_CANCEL"));
                    permissions.add(new SimpleGrantedAuthority("BON_SORTIE_READ"));
                    break;

                case "CHEF_ATELIER":
                    permissions.add(new SimpleGrantedAuthority("PRODUIT_READ"));
                    permissions.add(new SimpleGrantedAuthority("STOCK_READ"));
                    permissions.add(new SimpleGrantedAuthority("STOCK_HISTORIQUE"));
                    permissions.add(new SimpleGrantedAuthority("BON_SORTIE_CREATE"));
                    permissions.add(new SimpleGrantedAuthority("BON_SORTIE_READ"));
                    break;
            }

            return permissions;
        }

        private Set<GrantedAuthority> getAllPermissions() {
            return Set.of(
                new SimpleGrantedAuthority("FOURNISSEUR_CREATE"),
                new SimpleGrantedAuthority("FOURNISSEUR_UPDATE"),
                new SimpleGrantedAuthority("FOURNISSEUR_DELETE"),
                new SimpleGrantedAuthority("FOURNISSEUR_READ"),
                new SimpleGrantedAuthority("PRODUIT_CREATE"),
                new SimpleGrantedAuthority("PRODUIT_UPDATE"),
                new SimpleGrantedAuthority("PRODUIT_DELETE"),
                new SimpleGrantedAuthority("PRODUIT_READ"),
                new SimpleGrantedAuthority("PRODUIT_CONFIGURE_SEUIL"),
                new SimpleGrantedAuthority("COMMANDE_CREATE"),
                new SimpleGrantedAuthority("COMMANDE_UPDATE"),
                new SimpleGrantedAuthority("COMMANDE_VALIDATE"),
                new SimpleGrantedAuthority("COMMANDE_CANCEL"),
                new SimpleGrantedAuthority("COMMANDE_RECEIVE"),
                new SimpleGrantedAuthority("COMMANDE_READ"),
                new SimpleGrantedAuthority("STOCK_READ"),
                new SimpleGrantedAuthority("STOCK_VALORISATION_FIFO"),
                new SimpleGrantedAuthority("STOCK_HISTORIQUE"),
                new SimpleGrantedAuthority("BON_SORTIE_CREATE"),
                new SimpleGrantedAuthority("BON_SORTIE_VALIDATE"),
                new SimpleGrantedAuthority("BON_SORTIE_CANCEL"),
                new SimpleGrantedAuthority("BON_SORTIE_READ"),
                new SimpleGrantedAuthority("USER_MANAGE"),
                new SimpleGrantedAuthority("AUDIT_VIEW")
            );
        }
    }
}

