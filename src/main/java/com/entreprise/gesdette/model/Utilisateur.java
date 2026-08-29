package com.entreprise.gesdette.model;

import java.time.LocalDateTime;

/**
 * Représente un compte utilisateur ayant accès à l'application.
 */
public class Utilisateur {

    private int idUtilisateur;
    private String nom;
    private String prenom;
    private String login;
    private String motDePasseHache;
    private String role;                 // "ADMIN" ou "STANDARD"
    private boolean motDePasseTemporaire;
    private boolean actif;
    private LocalDateTime dateCreation;

    public Utilisateur() {
    }

    public Utilisateur(int idUtilisateur, String nom, String prenom, String login,
                        String motDePasseHache, String role, boolean motDePasseTemporaire,
                        boolean actif, LocalDateTime dateCreation) {
        this.idUtilisateur = idUtilisateur;
        this.nom = nom;
        this.prenom = prenom;
        this.login = login;
        this.motDePasseHache = motDePasseHache;
        this.role = role;
        this.motDePasseTemporaire = motDePasseTemporaire;
        this.actif = actif;
        this.dateCreation = dateCreation;
    }

    public int getIdUtilisateur() { return idUtilisateur; }
    public void setIdUtilisateur(int idUtilisateur) { this.idUtilisateur = idUtilisateur; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public String getNomComplet() { return prenom + " " + nom; }

    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }

    public String getMotDePasseHache() { return motDePasseHache; }
    public void setMotDePasseHache(String motDePasseHache) { this.motDePasseHache = motDePasseHache; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public boolean isAdministrateur() { return "ADMIN".equalsIgnoreCase(role) || "ADMINISTRATEUR".equalsIgnoreCase(role); }

    public boolean isMotDePasseTemporaire() { return motDePasseTemporaire; }
    public void setMotDePasseTemporaire(boolean motDePasseTemporaire) { this.motDePasseTemporaire = motDePasseTemporaire; }

    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
}
