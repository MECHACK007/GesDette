package com.entreprise.gesdette.dao;

import com.entreprise.gesdette.model.LigneProduit;
import com.entreprise.gesdette.model.OperationFournisseur;
import com.entreprise.gesdette.util.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Accès aux opérations d'un fournisseur — symétrique à OperationClientDao. */
public class OperationFournisseurDao {

    public void enregistrerOperationProduit(OperationFournisseur operation) throws SQLException {
        String requeteEnTete = "INSERT INTO operationsFournisseur (idFournisseur, typeOperation, dateOperation, idUtilisateur) "
                + "VALUES (?, 'PRODUIT', ?, ?)";
        String requeteLigne = "INSERT INTO lignesOperationFournisseur (idOperation, nomProduit, prixUnitaire, quantite, montantLigne) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection connexion = DatabaseConnection.obtenirConnexion()) {
            connexion.setAutoCommit(false);
            try {
                int idOperationGeneree;
                try (PreparedStatement statementEnTete = connexion.prepareStatement(requeteEnTete, Statement.RETURN_GENERATED_KEYS)) {
                    statementEnTete.setInt(1, operation.getIdFournisseur());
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

    public void enregistrerPaiement(OperationFournisseur operation) throws SQLException {
        String requeteSql = "INSERT INTO operationsFournisseur (idFournisseur, typeOperation, dateOperation, montantPaye, modePaiement, idUtilisateur) "
                + "VALUES (?, 'PAIEMENT', ?, ?, ?, ?)";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setInt(1, operation.getIdFournisseur());
            requetePreparee.setTimestamp(2, Timestamp.valueOf(operation.getDateOperation()));
            requetePreparee.setBigDecimal(3, operation.getMontantPaye());
            requetePreparee.setString(4, operation.getModePaiement());
            requetePreparee.setInt(5, operation.getIdUtilisateur());
            requetePreparee.executeUpdate();
        }
    }

    public List<OperationFournisseur> listerHistoriqueParFournisseur(int idFournisseur) throws SQLException {
        Map<Integer, OperationFournisseur> operationsParId = new LinkedHashMap<>();

        String requeteSql =
                "SELECT ofn.idOperation, ofn.typeOperation, ofn.dateOperation, ofn.montantPaye, ofn.modePaiement, ofn.idUtilisateur, " +
                "       l.idLigne, l.nomProduit, l.prixUnitaire, l.quantite " +
                "FROM operationsFournisseur ofn " +
                "LEFT JOIN lignesOperationFournisseur l ON l.idOperation = ofn.idOperation " +
                "WHERE ofn.idFournisseur = ? " +
                "ORDER BY ofn.dateOperation ASC, ofn.idOperation ASC";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setInt(1, idFournisseur);
            try (ResultSet resultat = requetePreparee.executeQuery()) {
                while (resultat.next()) {
                    int idOperation = resultat.getInt("idOperation");
                    OperationFournisseur operation = operationsParId.get(idOperation);

                    if (operation == null) {
                        operation = new OperationFournisseur();
                        operation.setIdOperation(idOperation);
                        operation.setIdFournisseur(idFournisseur);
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

        List<OperationFournisseur> operationsTriees = new ArrayList<>(operationsParId.values());
        BigDecimal soldeCourant = BigDecimal.ZERO;
        for (OperationFournisseur operation : operationsTriees) {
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
