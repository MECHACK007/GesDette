package com.entreprise.gesdette.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Représente un client et sa situation financière agrégée
 * (les totaux sont calculés côté base de données, jamais stockés en dur).
 */
public class Client {

    private int idClient;
    private String nomComplet;
    private String telephone;
    private String adresse;
    private String email;
    private LocalDateTime dateCreation;

    // Champs calculés (remplis par ClientDao lors des requêtes agrégées)
    private BigDecimal montantTotalDette = BigDecimal.ZERO;
    private BigDecimal montantTotalVerse = BigDecimal.ZERO;
    private LocalDateTime dateDerniereOperation;

    public Client() {
    }

    public Client(int idClient, String nomComplet, String telephone, String adresse, String email,
                  LocalDateTime dateCreation) {
        this.idClient = idClient;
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

    public int getIdClient() { return idClient; }
    public void setIdClient(int idClient) { this.idClient = idClient; }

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
