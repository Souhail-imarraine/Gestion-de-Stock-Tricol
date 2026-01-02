-- liquibase formatted sql

-- changeset security:005-create-security-tables
CREATE TABLE permissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255)
);

CREATE TABLE role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    FOREIGN KEY (role_id) REFERENCES roles(id),
    FOREIGN KEY (permission_id) REFERENCES permissions(id)
);

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    enabled BOOLEAN DEFAULT TRUE,
    account_non_expired BOOLEAN DEFAULT TRUE,
    account_non_locked BOOLEAN DEFAULT TRUE,
    credentials_non_expired BOOLEAN DEFAULT TRUE,
    role_id BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (role_id) REFERENCES roles(id)
);

CREATE TABLE user_permissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    granted BOOLEAN NOT NULL,
    granted_by BIGINT,
    granted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY unique_user_permission (user_id, permission_id),
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (permission_id) REFERENCES permissions(id)
);

CREATE TABLE refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token VARCHAR(500) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    expiry_date TIMESTAMP NOT NULL,
    revoked BOOLEAN DEFAULT FALSE,
    FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    action VARCHAR(100) NOT NULL,
    user_id BIGINT,
    details VARCHAR(1000),
    ip_address VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- changeset security:005-insert-permissions
INSERT INTO permissions (name, description) VALUES
('FOURNISSEUR_CREATE', 'Créer un fournisseur'),
('FOURNISSEUR_UPDATE', 'Modifier un fournisseur'),
('FOURNISSEUR_DELETE', 'Supprimer un fournisseur'),
('FOURNISSEUR_READ', 'Consulter les fournisseurs'),
('PRODUIT_CREATE', 'Créer un produit'),
('PRODUIT_UPDATE', 'Modifier un produit'),
('PRODUIT_DELETE', 'Supprimer un produit'),
('PRODUIT_READ', 'Consulter les produits'),
('PRODUIT_CONFIGURE_SEUIL', 'Configurer les seuils d''alerte'),
('COMMANDE_CREATE', 'Créer une commande'),
('COMMANDE_UPDATE', 'Modifier une commande'),
('COMMANDE_VALIDATE', 'Valider une commande'),
('COMMANDE_CANCEL', 'Annuler une commande'),
('COMMANDE_RECEIVE', 'Réceptionner une commande'),
('COMMANDE_READ', 'Consulter les commandes'),
('STOCK_READ', 'Consulter le stock'),
('STOCK_VALORISATION_FIFO', 'Voir la valorisation FIFO'),
('STOCK_HISTORIQUE', 'Consulter l''historique des mouvements'),
('BON_SORTIE_CREATE', 'Créer un bon de sortie'),
('BON_SORTIE_VALIDATE', 'Valider un bon de sortie'),
('BON_SORTIE_CANCEL', 'Annuler un bon de sortie'),
('BON_SORTIE_READ', 'Consulter les bons de sortie'),
('USER_MANAGE', 'Gérer les utilisateurs'),
('AUDIT_VIEW', 'Voir les logs d''audit');

-- changeset security:005-insert-roles
INSERT INTO roles (name, description) VALUES
('ADMIN', 'Administrateur système'),
('RESPONSABLE_ACHATS', 'Responsable des achats'),
('MAGASINIER', 'Magasinier'),
('CHEF_ATELIER', 'Chef d''atelier');

-- changeset security:005-assign-admin-permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p WHERE r.name = 'ADMIN';

-- changeset security:005-assign-responsable-achats-permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.name = 'RESPONSABLE_ACHATS' 
AND p.name IN (
    'FOURNISSEUR_CREATE', 'FOURNISSEUR_UPDATE', 'FOURNISSEUR_DELETE', 'FOURNISSEUR_READ',
    'PRODUIT_CREATE', 'PRODUIT_UPDATE', 'PRODUIT_DELETE', 'PRODUIT_READ', 'PRODUIT_CONFIGURE_SEUIL',
    'COMMANDE_CREATE', 'COMMANDE_UPDATE', 'COMMANDE_VALIDATE', 'COMMANDE_CANCEL', 'COMMANDE_READ',
    'STOCK_READ', 'STOCK_VALORISATION_FIFO', 'STOCK_HISTORIQUE',
    'BON_SORTIE_READ'
);

-- changeset security:005-assign-magasinier-permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.name = 'MAGASINIER' 
AND p.name IN (
    'FOURNISSEUR_READ',
    'PRODUIT_READ',
    'COMMANDE_RECEIVE', 'COMMANDE_READ',
    'STOCK_READ', 'STOCK_VALORISATION_FIFO', 'STOCK_HISTORIQUE',
    'BON_SORTIE_CREATE', 'BON_SORTIE_VALIDATE', 'BON_SORTIE_CANCEL', 'BON_SORTIE_READ'
);

-- changeset security:005-assign-chef-atelier-permissions
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p 
WHERE r.name = 'CHEF_ATELIER' 
AND p.name IN (
    'PRODUIT_READ',
    'STOCK_READ', 'STOCK_HISTORIQUE',
    'BON_SORTIE_CREATE', 'BON_SORTIE_READ'
);

-- rollback DROP TABLE IF EXISTS audit_logs;
-- rollback DROP TABLE IF EXISTS refresh_tokens;
-- rollback DROP TABLE IF EXISTS user_permissions;
-- rollback DROP TABLE IF EXISTS users;
-- rollback DROP TABLE IF EXISTS role_permissions;
-- rollback DROP TABLE IF EXISTS roles;
-- rollback DROP TABLE IF EXISTS permissions;
