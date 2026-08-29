package com.entreprise.gesdette.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Représente un fournisseur et la situation financière agrégée
 * (montants dus AU fournisseur — logique symétrique à Client).
 */
public class Fournisseur {

    private int idFournisseur;
    private String nomComplet;
    private String telephone;
    private String adresse;
    private String email;
    private LocalDateTime dateCreation;

    private BigDecimal montantTotalDette = BigDecimal.ZERO;
    private BigDecimal montantTotalVerse = BigDecimal.ZERO;
    private LocalDateTime dateDerniereOperation;

    public Fournisseur() {
    }

    public Fournisseur(int idFournisseur, String nomComplet, String telephone, String adresse,
                        String email, LocalDateTime dateCreation) {
        this.idFournisseur = idFournisseur;
        this.nomComplet = nomComplet;
        this.telephone = telephone;
        this.adresse = adresse;
        this.email = email;
        this.dateCreation = dateCreation;
    }

    public BigDecimal getResteAPayer() {
        return montantTotalDette.subtract(montantTotalVerse);
    }

    public boolean aDesOperations() {
        return dateDerniereOperation != null || montantTotalDette.compareTo(BigDecimal.ZERO) > 0 || montantTotalVerse.compareTo(BigDecimal.ZERO) > 0;
    }

    public boolean estSolde() {
        return aDesOperations() && getResteAPayer().compareTo(BigDecimal.ZERO) <= 0;
    }

    public String getStatut() {
        if (!aDesOperations()) {
            return "Aucun produit";
        }
        return estSolde() ? "Soldé" : "En cours";
    }

    public int getIdFournisseur() { return idFournisseur; }
    public void setIdFournisseur(int idFournisseur) { this.idFournisseur = idFournisseur; }

    public String getNomComplet() { return nomComplet; }
    public void setNomComplet(String nomComplet) { this.nomComplet = nomComplet; }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }

    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public BigDecimal getMontantTotalDette() { return montantTotalDette; }
    public void setMontantTotalDette(BigDecimal montantTotalDette) { this.montantTotalDette = montantTotalDette; }

    public BigDecimal getMontantTotalVerse() { return montantTotalVerse; }
    public void setMontantTotalVerse(BigDecimal montantTotalVerse) { this.montantTotalVerse = montantTotalVerse; }

    public LocalDateTime getDateDerniereOperation() { return dateDerniereOperation; }
    public void setDateDerniereOperation(LocalDateTime dateDerniereOperation) { this.dateDerniereOperation = dateDerniereOperation; }
}
