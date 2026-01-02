package org.tricol.supplierchain.enums;

public enum PermissionName {
    // Fournisseurs
    FOURNISSEUR_CREATE,
    FOURNISSEUR_UPDATE,
    FOURNISSEUR_DELETE,
    FOURNISSEUR_READ,

    // Produits
    PRODUIT_CREATE,
    PRODUIT_UPDATE,
    PRODUIT_DELETE,
    PRODUIT_READ,
    PRODUIT_CONFIGURE_SEUIL,

    // Commandes Fournisseurs
    COMMANDE_CREATE,
    COMMANDE_UPDATE,
    COMMANDE_VALIDATE,
    COMMANDE_CANCEL,
    COMMANDE_RECEIVE,
    COMMANDE_READ,

    // Stock & Lots
    STOCK_READ,
    STOCK_VALORISATION_FIFO,
    STOCK_HISTORIQUE,

    // Bons de Sortie
    BON_SORTIE_CREATE,
    BON_SORTIE_VALIDATE,
    BON_SORTIE_CANCEL,
    BON_SORTIE_READ,

    // Administration
    USER_MANAGE,
    AUDIT_VIEW
}
