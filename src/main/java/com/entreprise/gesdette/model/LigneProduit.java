package com.entreprise.gesdette.model;

import java.math.BigDecimal;

/**
 * Une ligne de produit à l'intérieur d'une opération (panier).
 * Utilisée aussi bien pour une opération client que fournisseur.
 */
public class LigneProduit {

    private int idLigne;
    private String nomProduit;
    private BigDecimal prixUnitaire;
    private int quantite;

    public LigneProduit() {
    }

    public LigneProduit(String nomProduit, BigDecimal prixUnitaire, int quantite) {
        this.nomProduit = nomProduit;
        this.prixUnitaire = prixUnitaire;
        this.quantite = quantite;
    }

    public BigDecimal getMontantLigne() {
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite));
    }

    public int getIdLigne() { return idLigne; }
    public void setIdLigne(int idLigne) { this.idLigne = idLigne; }

    public String getNomProduit() { return nomProduit; }
    public void setNomProduit(String nomProduit) { this.nomProduit = nomProduit; }

    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public void setPrixUnitaire(BigDecimal prixUnitaire) { this.prixUnitaire = prixUnitaire; }

    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }
}
