package com.entreprise.gesdette.util;

import com.entreprise.gesdette.model.Utilisateur;

/**
 * Conserve l'utilisateur actuellement connecté pendant toute la durée
 * de vie de l'application (singleton simple, un seul utilisateur actif
 * par instance de l'application sur un poste donné).
 */
public class SessionUtilisateur {

    private static Utilisateur utilisateurConnecte;

    private SessionUtilisateur() {
    }

    public static void demarrerSession(Utilisateur utilisateur) {
        utilisateurConnecte = utilisateur;
    }

    public static Utilisateur getUtilisateurConnecte() {
        return utilisateurConnecte;
    }

    public static boolean estAdministrateur() {
        return utilisateurConnecte != null && utilisateurConnecte.isAdministrateur();
    }

    public static void terminerSession() {
        utilisateurConnecte = null;
    }
}
