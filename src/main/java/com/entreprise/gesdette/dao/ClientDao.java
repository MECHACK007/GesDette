package com.entreprise.gesdette.dao;

import com.entreprise.gesdette.model.Client;
import com.entreprise.gesdette.util.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Accès aux données des clients. Les totaux (dette, versé) ne sont
 * jamais stockés en dur : ils sont recalculés à chaque requête à
 * partir des opérations, pour rester toujours exacts (cahier des
 * charges §9.6).
 */
public class ClientDao {

    private static final String REQUETE_BASE_AVEC_TOTAUX =
            "SELECT c.idClient, c.nomComplet, c.telephone, c.adresse, c.email, c.dateCreation, " +
            "  (SELECT COALESCE(SUM(l.montantLigne), 0) FROM operationsClient oc JOIN lignesOperationClient l ON l.idOperation = oc.idOperation WHERE oc.idClient = c.idClient AND oc.typeOperation = 'PRODUIT') AS montantTotalDette, " +
            "  (SELECT COALESCE(SUM(oc.montantPaye), 0) FROM operationsClient oc WHERE oc.idClient = c.idClient AND oc.typeOperation = 'PAIEMENT') AS montantTotalVerse, " +
            "  (SELECT MAX(oc.dateOperation) FROM operationsClient oc WHERE oc.idClient = c.idClient) AS dateDerniereOperation " +
            "FROM clients c ";

    public List<Client> listerTousAvecTotaux() throws SQLException {
        List<Client> listeClients = new ArrayList<>();
        String requeteSql = REQUETE_BASE_AVEC_TOTAUX + "ORDER BY c.nomComplet";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql);
             ResultSet resultat = requetePreparee.executeQuery()) {

            while (resultat.next()) {
                listeClients.add(construireClientDepuisResultat(resultat));
            }
        }
        return listeClients;
    }

    public List<Client> rechercherParNom(String motCleRecherche) throws SQLException {
        List<Client> listeClients = new ArrayList<>();
        String requeteSql = REQUETE_BASE_AVEC_TOTAUX + "WHERE c.nomComplet LIKE ? ORDER BY c.nomComplet";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setString(1, "%" + motCleRecherche + "%");
            try (ResultSet resultat = requetePreparee.executeQuery()) {
                while (resultat.next()) {
                    listeClients.add(construireClientDepuisResultat(resultat));
                }
            }
        }
        return listeClients;
    }

    public Client trouverParId(int idClient) throws SQLException {
        String requeteSql = REQUETE_BASE_AVEC_TOTAUX + "WHERE c.idClient = ?";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setInt(1, idClient);
            try (ResultSet resultat = requetePreparee.executeQuery()) {
                if (resultat.next()) {
                    return construireClientDepuisResultat(resultat);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Requête de secours directe
        String requeteSimple = "SELECT idClient, nomComplet, telephone, adresse, email, dateCreation FROM clients WHERE idClient = ?";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement req = connexion.prepareStatement(requeteSimple)) {
            req.setInt(1, idClient);
            try (ResultSet res = req.executeQuery()) {
                if (res.next()) {
                    Client c = new Client();
                    c.setIdClient(res.getInt("idClient"));
                    c.setNomComplet(res.getString("nomComplet"));
                    c.setTelephone(res.getString("telephone"));
                    c.setAdresse(res.getString("adresse"));
                    c.setEmail(res.getString("email"));
                    return c;
                }
            }
        }
        return null;
    }

    public int creer(Client nouveauClient) throws SQLException {
        String requeteSql = "INSERT INTO clients (nomComplet, telephone, adresse, email) VALUES (?, ?, ?, ?)";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql, Statement.RETURN_GENERATED_KEYS)) {

            requetePreparee.setString(1, nouveauClient.getNomComplet());
            requetePreparee.setString(2, nouveauClient.getTelephone());
            requetePreparee.setString(3, nouveauClient.getAdresse());
            requetePreparee.setString(4, nouveauClient.getEmail());
            requetePreparee.executeUpdate();

            try (ResultSet clesGenerees = requetePreparee.getGeneratedKeys()) {
                if (clesGenerees.next()) {
                    return clesGenerees.getInt(1);
                }
            }
        }
        return -1;
    }

    public void modifier(Client client) throws SQLException {
        String requeteSql = "UPDATE clients SET nomComplet = ?, telephone = ?, adresse = ?, email = ? WHERE idClient = ?";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setString(1, client.getNomComplet());
            requetePreparee.setString(2, client.getTelephone());
            requetePreparee.setString(3, client.getAdresse());
            requetePreparee.setString(4, client.getEmail());
            requetePreparee.setInt(5, client.getIdClient());
            requetePreparee.executeUpdate();
        }
    }

    public void supprimer(int idClient) throws SQLException {
        String requeteSql = "DELETE FROM clients WHERE idClient = ?";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setInt(1, idClient);
            requetePreparee.executeUpdate();
        }
    }

    /** Nombre de clients dont le reste à payer est strictement positif. */
    public int compterClientsEnCours() throws SQLException {
        String requeteSql = "SELECT COUNT(*) AS nombre FROM (" + REQUETE_BASE_AVEC_TOTAUX +
                "GROUP BY c.idClient HAVING montantTotalDette - montantTotalVerse > 0) AS sousRequete";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql);
             ResultSet resultat = requetePreparee.executeQuery()) {

            return resultat.next() ? resultat.getInt("nombre") : 0;
        }
    }

    /** Somme du reste à payer de tous les clients (utilisée par le tableau de bord). */
    public BigDecimal calculerMontantTotalDettesClients() throws SQLException {
        String requeteSql = "SELECT COALESCE(SUM(montantTotalDette - montantTotalVerse), 0) AS total FROM (" +
                REQUETE_BASE_AVEC_TOTAUX + "GROUP BY c.idClient) AS sousRequete " +
                "WHERE montantTotalDette - montantTotalVerse > 0";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql);
             ResultSet resultat = requetePreparee.executeQuery()) {

            return resultat.next() ? resultat.getBigDecimal("total") : BigDecimal.ZERO;
        }
    }

    private Client construireClientDepuisResultat(ResultSet resultat) throws SQLException {
        Client client = new Client();
        client.setIdClient(resultat.getInt("idClient"));
        client.setNomComplet(resultat.getString("nomComplet"));
        client.setTelephone(resultat.getString("telephone"));
        client.setAdresse(resultat.getString("adresse"));
        client.setEmail(resultat.getString("email"));

        try {
            Timestamp dateCreation = resultat.getTimestamp("dateCreation");
            if (dateCreation != null) {
                client.setDateCreation(dateCreation.toLocalDateTime());
            }
        } catch (Exception e) {
            // Ignorer les erreurs de format de date SQLite
        }

        BigDecimal mDette = resultat.getBigDecimal("montantTotalDette");
        client.setMontantTotalDette(mDette != null ? mDette : BigDecimal.ZERO);

        BigDecimal mVerse = resultat.getBigDecimal("montantTotalVerse");
        client.setMontantTotalVerse(mVerse != null ? mVerse : BigDecimal.ZERO);

        try {
            Timestamp dateDerniereOperation = resultat.getTimestamp("dateDerniereOperation");
            if (dateDerniereOperation != null) {
                client.setDateDerniereOperation(dateDerniereOperation.toLocalDateTime());
            }
        } catch (Exception e) {
            // Ignorer les erreurs de format de date SQLite
        }
        return client;
    }
}
