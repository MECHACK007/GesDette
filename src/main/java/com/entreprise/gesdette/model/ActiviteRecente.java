package com.entreprise.gesdette.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Une ligne d'activité récente affichée sur le tableau de bord,
 * combinant les opérations clients et fournisseurs.
 */
public class ActiviteRecente {

    private String nomTiers;
    private boolean concerneUnClient;   // true = client, false = fournisseur
    private String typeOperation;       // PRODUIT ou PAIEMENT
    private BigDecimal montant;
    private LocalDateTime dateOperation;
    private String descriptionCourte;   // ex. "Ciment x 10" ou "Espèces"

    public ActiviteRecente(String nomTiers, boolean concerneUnClient, String typeOperation,
                            BigDecimal montant, LocalDateTime dateOperation, String descriptionCourte) {
        this.nomTiers = nomTiers;
        this.concerneUnClient = concerneUnClient;
        this.typeOperation = typeOperation;
        this.montant = montant;
        this.dateOperation = dateOperation;
        this.descriptionCourte = descriptionCourte;
    }

    public boolean estUnPaiement() {
        return "PAIEMENT".equals(typeOperation);
    }

    public String getNomTiers() { return nomTiers; }
    public boolean isConcerneUnClient() { return concerneUnClient; }
    public String getTypeOperation() { return typeOperation; }
    public BigDecimal getMontant() { return montant; }
    public LocalDateTime getDateOperation() { return dateOperation; }
    public String getDescriptionCourte() { return descriptionCourte; }
}
