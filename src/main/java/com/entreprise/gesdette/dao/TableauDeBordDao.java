package com.entreprise.gesdette.dao;

import com.entreprise.gesdette.model.ActiviteRecente;
import com.entreprise.gesdette.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Requêtes agrégées dédiées au tableau de bord. */
public class TableauDeBordDao {

    /**
     * Retourne les dernières opérations, tous types confondus (clients
     * et fournisseurs), triées de la plus récente à la plus ancienne.
     */
    public List<ActiviteRecente> listerActiviteRecente(int nombreMaximum) throws SQLException {
        return listerActiviteRecente(nombreMaximum, 0);
    }

    public List<ActiviteRecente> listerActiviteRecente(int limite, int offset) throws SQLException {
        List<ActiviteRecente> listeActivite = new ArrayList<>();

        String requeteSql =
            "SELECT c.nomComplet AS nomTiers, TRUE AS concerneUnClient, oc.typeOperation, " +
            "       oc.dateOperation, oc.montantPaye AS montantPaiement, " +
            "       (SELECT COALESCE(SUM(l.montantLigne),0) FROM lignesOperationClient l WHERE l.idOperation = oc.idOperation) AS montantProduits, " +
            "       oc.modePaiement, " +
            "       (SELECT GROUP_CONCAT(l2.nomProduit SEPARATOR ', ') FROM lignesOperationClient l2 WHERE l2.idOperation = oc.idOperation) AS descriptionProduits " +
            "FROM operationsClient oc JOIN clients c ON c.idClient = oc.idClient " +
            "UNION ALL " +
            "SELECT f.nomComplet AS nomTiers, FALSE AS concerneUnClient, ofn.typeOperation, " +
            "       ofn.dateOperation, ofn.montantPaye AS montantPaiement, " +
            "       (SELECT COALESCE(SUM(l.montantLigne),0) FROM lignesOperationFournisseur l WHERE l.idOperation = ofn.idOperation) AS montantProduits, " +
            "       ofn.modePaiement, " +
            "       (SELECT GROUP_CONCAT(l2.nomProduit SEPARATOR ', ') FROM lignesOperationFournisseur l2 WHERE l2.idOperation = ofn.idOperation) AS descriptionProduits " +
            "FROM operationsFournisseur ofn JOIN fournisseurs f ON f.idFournisseur = ofn.idFournisseur " +
            "ORDER BY dateOperation DESC " +
            "LIMIT ? OFFSET ?";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setInt(1, limite);
            requetePreparee.setInt(2, offset);
            try (ResultSet resultat = requetePreparee.executeQuery()) {
                while (resultat.next()) {
                    boolean estPaiement = "PAIEMENT".equals(resultat.getString("typeOperation"));
                    String description;
                    java.math.BigDecimal montant;

                    if (estPaiement) {
                        description = resultat.getString("modePaiement");
                        montant = resultat.getBigDecimal("montantPaiement");
                    } else {
                        description = resultat.getString("descriptionProduits");
                        montant = resultat.getBigDecimal("montantProduits");
                    }

                    listeActivite.add(new ActiviteRecente(
                            resultat.getString("nomTiers"),
                            resultat.getBoolean("concerneUnClient"),
                            resultat.getString("typeOperation"),
                            montant,
                            resultat.getTimestamp("dateOperation").toLocalDateTime(),
                            description
                    ));
                }
            }
        }
        return listeActivite;
    }

    public int compterTotalActivitesRecentes() throws SQLException {
        String requeteSql = "SELECT (SELECT COUNT(*) FROM operationsClient) + (SELECT COUNT(*) FROM operationsFournisseur) AS total";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql);
             ResultSet resultat = requetePreparee.executeQuery()) {
            return resultat.next() ? resultat.getInt("total") : 0;
        }
    }
}
