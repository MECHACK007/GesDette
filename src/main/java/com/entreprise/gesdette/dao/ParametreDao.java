package com.entreprise.gesdette.dao;

import com.entreprise.gesdette.model.ParametresApplication;
import com.entreprise.gesdette.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Accès à la ligne unique de paramètres d'entreprise (table
 * parametresApplication, id = 1 — voir database/gesdette.sql).
 */
public class ParametreDao {

    public ParametresApplication charger() throws SQLException {
        ParametresApplication parametres = new ParametresApplication();
        String requeteSql = "SELECT nomEntreprise, devise FROM parametresApplication WHERE id = 1";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql);
             ResultSet resultat = requetePreparee.executeQuery()) {
            if (resultat.next()) {
                parametres.setNomEntreprise(resultat.getString("nomEntreprise"));
                parametres.setDevise(resultat.getString("devise"));
            }
        }
        return parametres;
    }

    public void enregistrer(String nomEntreprise, String devise) throws SQLException {
        String requeteSql = "UPDATE parametresApplication SET nomEntreprise = ?, devise = ? WHERE id = 1";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {
            requetePreparee.setString(1, nomEntreprise);
            requetePreparee.setString(2, devise);
            requetePreparee.executeUpdate();
        }
    }
}
