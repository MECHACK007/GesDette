package com.entreprise.gesdette.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Une opération sur le compte d'un client : soit un dépôt de produits
 * (une ou plusieurs lignes), soit un paiement.
 */
public class OperationClient {

    public static final String TYPE_PRODUIT = "PRODUIT";
    public static final String TYPE_PAIEMENT = "PAIEMENT";

    private int idOperation;
    private int idClient;
    private String typeOperation;               // PRODUIT ou PAIEMENT
    private LocalDateTime dateOperation;
    private BigDecimal montantPaye;              // rempli seulement si type = PAIEMENT
    private String modePaiement;                 // rempli seulement si type = PAIEMENT
    private int idUtilisateur;
    private List<LigneProduit> lignesProduits = new ArrayList<>();

    // Champ calculé, rempli par OperationClientDao pour l'affichage de l'historique
    private BigDecimal soldeApresOperation = BigDecimal.ZERO;

    public OperationClient() {
    }

    public BigDecimal getMontantProduits() {
        BigDecimal total = BigDecimal.ZERO;
        for (LigneProduit ligne : lignesProduits) {
            total = total.add(ligne.getMontantLigne());
        }
        return total;
    }

    public boolean estOperationProduit() {
        return TYPE_PRODUIT.equals(typeOperation);
    }

    public int getIdOperation() { return idOperation; }
    public void setIdOperation(int idOperation) { this.idOperation = idOperation; }

    public int getIdClient() { return idClient; }
    public void setIdClient(int idClient) { this.idClient = idClient; }

    public String getTypeOperation() { return typeOperation; }
    public void setTypeOperation(String typeOperation) { this.typeOperation = typeOperation; }

    public LocalDateTime getDateOperation() { return dateOperation; }
    public void setDateOperation(LocalDateTime dateOperation) { this.dateOperation = dateOperation; }

    public BigDecimal getMontantPaye() { return montantPaye; }
    public void setMontantPaye(BigDecimal montantPaye) { this.montantPaye = montantPaye; }

    public String getModePaiement() { return modePaiement; }
    public void setModePaiement(String modePaiement) { this.modePaiement = modePaiement; }

    public int getIdUtilisateur() { return idUtilisateur; }
    public void setIdUtilisateur(int idUtilisateur) { this.idUtilisateur = idUtilisateur; }

    public List<LigneProduit> getLignesProduits() { return lignesProduits; }
    public void setLignesProduits(List<LigneProduit> lignesProduits) { this.lignesProduits = lignesProduits; }

    public BigDecimal getSoldeApresOperation() { return soldeApresOperation; }
    public void setSoldeApresOperation(BigDecimal soldeApresOperation) { this.soldeApresOperation = soldeApresOperation; }
}
