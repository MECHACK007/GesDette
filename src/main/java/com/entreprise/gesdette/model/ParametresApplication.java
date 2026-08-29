package com.entreprise.gesdette.model;

/**
 * Paramètres globaux de l'entreprise (nom affiché, devise utilisée pour
 * formater les montants dans toute l'application). Une seule ligne existe
 * en base (voir ParametreDao).
 */
public class ParametresApplication {

    private String nomEntreprise = "GesDette Enterprise";
    private String devise = "FCFA";

    public String getNomEntreprise() { return nomEntreprise; }
    public void setNomEntreprise(String nomEntreprise) { this.nomEntreprise = nomEntreprise; }

    public String getDevise() { return devise; }
    public void setDevise(String devise) { this.devise = devise; }
}
