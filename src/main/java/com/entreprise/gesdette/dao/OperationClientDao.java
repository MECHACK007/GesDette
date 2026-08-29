package com.entreprise.gesdette.dao;

import com.entreprise.gesdette.model.LigneProduit;
import com.entreprise.gesdette.model.OperationClient;
import com.entreprise.gesdette.util.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Accès aux opérations d'un client (dépôts de produits en panier,
 * ou paiements). Une opération de type PRODUIT peut contenir une ou
 * plusieurs lignes (voir cahier des charges — historique groupé).
 */
public class OperationClientDao {

    /**
     * Enregistre une opération de type PRODUIT avec une ou plusieurs
     * lignes, dans une transaction (en-tête + lignes, tout ou rien).
     */
    public void enregistrerOperationProduit(OperationClient operation) throws SQLException {
        String requeteEnTete = "INSERT INTO operationsClient (idClient, typeOperation, dateOperation, idUtilisateur) "
                + "VALUES (?, 'PRODUIT', ?, ?)";
        String requeteLigne = "INSERT INTO lignesOperationClient (idOperation, nomProduit, prixUnitaire, quantite, montantLigne) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection connexion = DatabaseConnection.obtenirConnexion()) {
            connexion.setAutoCommit(false);
            try {
                int idOperationGeneree;
                try (PreparedStatement statementEnTete = connexion.prepareStatement(requeteEnTete, Statement.RETURN_GENERATED_KEYS)) {
                    statementEnTete.setInt(1, operation.getIdClient());
                    statementEnTete.setTimestamp(2, Timestamp.valueOf(operation.getDateOperation()));
                    statementEnTete.setInt(3, operation.getIdUtilisateur());
                    statementEnTete.executeUpdate();

                    try (ResultSet clesGenerees = statementEnTete.getGeneratedKeys()) {
                        clesGenerees.next();
                        idOperationGeneree = clesGenerees.getInt(1);
                    }
                }

                try (PreparedStatement statementLigne = connexion.prepareStatement(requeteLigne)) {
                    for (LigneProduit ligne : operation.getLignesProduits()) {
                        statementLigne.setInt(1, idOperationGeneree);
                        statementLigne.setString(2, ligne.getNomProduit());
                        statementLigne.setBigDecimal(3, ligne.getPrixUnitaire());
                        statementLigne.setInt(4, ligne.getQuantite());
                        statementLigne.setBigDecimal(5, ligne.getMontantLigne());
                        statementLigne.addBatch();
                    }
                    statementLigne.executeBatch();
                }

                connexion.commit();
            } catch (SQLException erreurTransaction) {
                connexion.rollback();
                throw erreurTransaction;
            } finally {
                connexion.setAutoCommit(true);
            }
        }
    }

    /** Enregistre un paiement (pas de lignes de produits associées). */
    public void enregistrerPaiement(OperationClient operation) throws SQLException {
        String requeteSql = "INSERT INTO operationsClient (idClient, typeOperation, dateOperation, montantPaye, modePaiement, idUtilisateur) "
                + "VALUES (?, 'PAIEMENT', ?, ?, ?, ?)";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setInt(1, operation.getIdClient());
            requetePreparee.setTimestamp(2, Timestamp.valueOf(operation.getDateOperation()));
            requetePreparee.setBigDecimal(3, operation.getMontantPaye());
            requetePreparee.setString(4, operation.getModePaiement());
            requetePreparee.setInt(5, operation.getIdUtilisateur());
            requetePreparee.executeUpdate();
        }
    }

    /**
     * Retourne l'historique complet d'un client, du plus récent au plus
     * ancien, avec le solde recalculé après chaque opération et les
     * lignes de produits regroupées par opération (pour l'affichage
     * dépliable de l'écran Détail client).
     */
    public List<OperationClient> listerHistoriqueParClient(int idClient) throws SQLException {
        Map<Integer, OperationClient> operationsParId = new LinkedHashMap<>();

        String requeteSql =
                "SELECT oc.idOperation, oc.typeOperation, oc.dateOperation, oc.montantPaye, oc.modePaiement, oc.idUtilisateur, " +
                "       l.idLigne, l.nomProduit, l.prixUnitaire, l.quantite " +
                "FROM operationsClient oc " +
                "LEFT JOIN lignesOperationClient l ON l.idOperation = oc.idOperation " +
                "WHERE oc.idClient = ? " +
                "ORDER BY oc.dateOperation ASC, oc.idOperation ASC";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setInt(1, idClient);
            try (ResultSet resultat = requetePreparee.executeQuery()) {
                while (resultat.next()) {
                    int idOperation = resultat.getInt("idOperation");
                    OperationClient operation = operationsParId.get(idOperation);

                    if (operation == null) {
                        operation = new OperationClient();
                        operation.setIdOperation(idOperation);
                        operation.setIdClient(idClient);
                        operation.setTypeOperation(resultat.getString("typeOperation"));
                        operation.setDateOperation(resultat.getTimestamp("dateOperation").toLocalDateTime());
                        operation.setMontantPaye(resultat.getBigDecimal("montantPaye"));
                        operation.setModePaiement(resultat.getString("modePaiement"));
                        operation.setIdUtilisateur(resultat.getInt("idUtilisateur"));
                        operationsParId.put(idOperation, operation);
                    }

                    String nomProduit = resultat.getString("nomProduit");
                    if (nomProduit != null) {
                        LigneProduit ligne = new LigneProduit(
                                nomProduit,
                                resultat.getBigDecimal("prixUnitaire"),
                                resultat.getInt("quantite")
                        );
                        ligne.setIdLigne(resultat.getInt("idLigne"));
                        operation.getLignesProduits().add(ligne);
                    }
                }
            }
        }

        // Calcul du solde progressif (ordre chronologique croissant), puis
        // inversion pour un affichage du plus récent au plus ancien.
        List<OperationClient> operationsTriees = new ArrayList<>(operationsParId.values());
        BigDecimal soldeCourant = BigDecimal.ZERO;
        for (OperationClient operation : operationsTriees) {
            if (operation.estOperationProduit()) {
                soldeCourant = soldeCourant.add(operation.getMontantProduits());
            } else {
                soldeCourant = soldeCourant.subtract(operation.getMontantPaye());
            }
            operation.setSoldeApresOperation(soldeCourant);
        }

        java.util.Collections.reverse(operationsTriees);
        return operationsTriees;
    }
}
