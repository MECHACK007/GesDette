package com.entreprise.gesdette.dao;

import com.entreprise.gesdette.model.Utilisateur;
import com.entreprise.gesdette.util.DatabaseConnection;
import com.entreprise.gesdette.util.MotDePasseUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UtilisateurDao {

    /**
     * Vérifie les identifiants saisis sur l'écran de connexion.
     * Retourne l'utilisateur si les identifiants sont valides et le
     * compte actif, sinon null (cahier des charges §4.1).
     */
    public Utilisateur authentifier(String login, String motDePasseSaisi) throws SQLException {
        if (login == null) login = "";
        if (motDePasseSaisi == null) motDePasseSaisi = "";

        login = login.trim();
        motDePasseSaisi = motDePasseSaisi.trim();

        String requeteSql = "SELECT * FROM utilisateurs WHERE LOWER(login) = LOWER(?) AND (actif = TRUE OR actif = 1 OR actif IS NULL)";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setString(1, login);
            try (ResultSet resultat = requetePreparee.executeQuery()) {
                while (resultat.next()) {
                    String motDePasseHache = resultat.getString("motDePasse");
                    if (MotDePasseUtil.verifier(motDePasseSaisi, motDePasseHache)) {
                        return construireUtilisateurDepuisResultat(resultat);
                    }
                }
            }
        }

        return null;
    }

    public List<Utilisateur> listerTous() throws SQLException {
        List<Utilisateur> listeUtilisateurs = new ArrayList<>();
        String requeteSql = "SELECT * FROM utilisateurs ORDER BY nom, prenom";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql);
             ResultSet resultat = requetePreparee.executeQuery()) {

            while (resultat.next()) {
                listeUtilisateurs.add(construireUtilisateurDepuisResultat(resultat));
            }
        }
        return listeUtilisateurs;
    }

    public void creer(Utilisateur nouvelUtilisateur, String motDePasseEnClair) throws SQLException {
        String requeteSql = "INSERT INTO utilisateurs (nom, prenom, login, motDePasse, role, motDePasseTemporaire) "
                + "VALUES (?, ?, ?, ?, ?, TRUE)";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setString(1, nouvelUtilisateur.getNom());
            requetePreparee.setString(2, nouvelUtilisateur.getPrenom());
            requetePreparee.setString(3, nouvelUtilisateur.getLogin());
            requetePreparee.setString(4, MotDePasseUtil.hacher(motDePasseEnClair));
            requetePreparee.setString(5, nouvelUtilisateur.getRole());
            requetePreparee.executeUpdate();
        }
    }

    /**
     * Réinitialise le mot de passe d'un utilisateur (action réservée à
     * l'administrateur) et retourne le mot de passe temporaire en clair
     * afin qu'il soit affiché et communiqué à l'utilisateur concerné.
     */
    public String reinitialiserMotDePasse(int idUtilisateur) throws SQLException {
        String motDePasseTemporaire = MotDePasseUtil.genererMotDePasseTemporaire();
        String requeteSql = "UPDATE utilisateurs SET motDePasse = ?, motDePasseTemporaire = TRUE WHERE idUtilisateur = ?";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setString(1, MotDePasseUtil.hacher(motDePasseTemporaire));
            requetePreparee.setInt(2, idUtilisateur);
            requetePreparee.executeUpdate();
        }
        return motDePasseTemporaire;
    }

    /**
     * Définit un nouveau mot de passe choisi par l'utilisateur lui-même
     * (écran de changement de mot de passe obligatoire) et lève le
     * drapeau motDePasseTemporaire.
     */
    public void changerMotDePasse(int idUtilisateur, String nouveauMotDePasseEnClair) throws SQLException {
        String requeteSql = "UPDATE utilisateurs SET motDePasse = ?, motDePasseTemporaire = FALSE WHERE idUtilisateur = ?";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setString(1, MotDePasseUtil.hacher(nouveauMotDePasseEnClair));
            requetePreparee.setInt(2, idUtilisateur);
            requetePreparee.executeUpdate();
        }
    }

    public void modifierStatutActif(int idUtilisateur, boolean actif) throws SQLException {
        String requeteSql = "UPDATE utilisateurs SET actif = ? WHERE idUtilisateur = ?";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setBoolean(1, actif);
            requetePreparee.setInt(2, idUtilisateur);
            requetePreparee.executeUpdate();
        }
    }

    private Utilisateur construireUtilisateurDepuisResultat(ResultSet resultat) throws SQLException {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setIdUtilisateur(resultat.getInt("idUtilisateur"));
        utilisateur.setNom(resultat.getString("nom"));
        utilisateur.setPrenom(resultat.getString("prenom"));
        utilisateur.setLogin(resultat.getString("login"));
        utilisateur.setMotDePasseHache(resultat.getString("motDePasse"));
        utilisateur.setRole(resultat.getString("role"));
        utilisateur.setMotDePasseTemporaire(resultat.getBoolean("motDePasseTemporaire"));
        utilisateur.setActif(resultat.getBoolean("actif"));
        Timestamp dateCreation = resultat.getTimestamp("dateCreation");
        if (dateCreation != null) {
            utilisateur.setDateCreation(dateCreation.toLocalDateTime());
        }
        return utilisateur;
    }
}
