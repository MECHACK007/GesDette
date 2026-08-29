package com.entreprise.gesdette.dao;

import com.entreprise.gesdette.model.Fournisseur;
import com.entreprise.gesdette.util.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Accès aux données des fournisseurs — logique symétrique à ClientDao,
 * les montants représentent ici ce que l'entreprise doit AU fournisseur.
 */
public class FournisseurDao {

    private static final String REQUETE_BASE_AVEC_TOTAUX =
            "SELECT f.idFournisseur, f.nomComplet, f.telephone, f.adresse, f.email, f.dateCreation, " +
            "  (SELECT COALESCE(SUM(l.montantLigne), 0) FROM operationsFournisseur op JOIN lignesOperationFournisseur l ON l.idOperation = op.idOperation WHERE op.idFournisseur = f.idFournisseur AND op.typeOperation = 'PRODUIT') AS montantTotalDette, " +
            "  (SELECT COALESCE(SUM(op.montantPaye), 0) FROM operationsFournisseur op WHERE op.idFournisseur = f.idFournisseur AND op.typeOperation = 'PAIEMENT') AS montantTotalVerse, " +
            "  (SELECT MAX(op.dateOperation) FROM operationsFournisseur op WHERE op.idFournisseur = f.idFournisseur) AS dateDerniereOperation " +
            "FROM fournisseurs f ";

    public List<Fournisseur> listerTousAvecTotaux() throws SQLException {
        List<Fournisseur> listeFournisseurs = new ArrayList<>();
        String requeteSql = REQUETE_BASE_AVEC_TOTAUX + "ORDER BY f.nomComplet";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql);
             ResultSet resultat = requetePreparee.executeQuery()) {

            while (resultat.next()) {
                listeFournisseurs.add(construireFournisseurDepuisResultat(resultat));
            }
        }
        return listeFournisseurs;
    }

    public List<Fournisseur> rechercherParNom(String motCleRecherche) throws SQLException {
        List<Fournisseur> listeFournisseurs = new ArrayList<>();
        String requeteSql = REQUETE_BASE_AVEC_TOTAUX + "WHERE f.nomComplet LIKE ? ORDER BY f.nomComplet";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setString(1, "%" + motCleRecherche + "%");
            try (ResultSet resultat = requetePreparee.executeQuery()) {
                while (resultat.next()) {
                    listeFournisseurs.add(construireFournisseurDepuisResultat(resultat));
                }
            }
        }
        return listeFournisseurs;
    }

    public Fournisseur trouverParId(int idFournisseur) throws SQLException {
        String requeteSql = REQUETE_BASE_AVEC_TOTAUX + "WHERE f.idFournisseur = ?";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setInt(1, idFournisseur);
            try (ResultSet resultat = requetePreparee.executeQuery()) {
                if (resultat.next()) {
                    return construireFournisseurDepuisResultat(resultat);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Requête de secours directe sans jointure complexe
        String requeteSimple = "SELECT idFournisseur, nomComplet, telephone, adresse, email, dateCreation FROM fournisseurs WHERE idFournisseur = ?";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement req = connexion.prepareStatement(requeteSimple)) {
            req.setInt(1, idFournisseur);
            try (ResultSet res = req.executeQuery()) {
                if (res.next()) {
                    Fournisseur f = new Fournisseur();
                    f.setIdFournisseur(res.getInt("idFournisseur"));
                    f.setNomComplet(res.getString("nomComplet"));
                    f.setTelephone(res.getString("telephone"));
                    f.setAdresse(res.getString("adresse"));
                    f.setEmail(res.getString("email"));
                    return f;
                }
            }
        }
        return null;
    }

    public int creer(Fournisseur nouveauFournisseur) throws SQLException {
        String requeteSql = "INSERT INTO fournisseurs (nomComplet, telephone, adresse, email) VALUES (?, ?, ?, ?)";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql, Statement.RETURN_GENERATED_KEYS)) {

            requetePreparee.setString(1, nouveauFournisseur.getNomComplet());
            requetePreparee.setString(2, nouveauFournisseur.getTelephone());
            requetePreparee.setString(3, nouveauFournisseur.getAdresse());
            requetePreparee.setString(4, nouveauFournisseur.getEmail());
            requetePreparee.executeUpdate();

            try (ResultSet clesGenerees = requetePreparee.getGeneratedKeys()) {
                if (clesGenerees.next()) {
                    return clesGenerees.getInt(1);
                }
            }
        }
        return -1;
    }

    public void modifier(Fournisseur fournisseur) throws SQLException {
        String requeteSql = "UPDATE fournisseurs SET nomComplet = ?, telephone = ?, adresse = ?, email = ? WHERE idFournisseur = ?";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setString(1, fournisseur.getNomComplet());
            requetePreparee.setString(2, fournisseur.getTelephone());
            requetePreparee.setString(3, fournisseur.getAdresse());
            requetePreparee.setString(4, fournisseur.getEmail());
            requetePreparee.setInt(5, fournisseur.getIdFournisseur());
            requetePreparee.executeUpdate();
        }
    }

    public void supprimer(int idFournisseur) throws SQLException {
        String requeteSql = "DELETE FROM fournisseurs WHERE idFournisseur = ?";
        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql)) {

            requetePreparee.setInt(1, idFournisseur);
            requetePreparee.executeUpdate();
        }
    }

    public int compterFournisseursEnCours() throws SQLException {
        String requeteSql = "SELECT COUNT(*) AS nombre FROM (" + REQUETE_BASE_AVEC_TOTAUX +
                "GROUP BY f.idFournisseur HAVING montantTotalDette - montantTotalVerse > 0) AS sousRequete";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql);
             ResultSet resultat = requetePreparee.executeQuery()) {

            return resultat.next() ? resultat.getInt("nombre") : 0;
        }
    }

    public BigDecimal calculerMontantTotalDettesFournisseurs() throws SQLException {
        String requeteSql = "SELECT COALESCE(SUM(montantTotalDette - montantTotalVerse), 0) AS total FROM (" +
                REQUETE_BASE_AVEC_TOTAUX + "GROUP BY f.idFournisseur) AS sousRequete " +
                "WHERE montantTotalDette - montantTotalVerse > 0";

        try (Connection connexion = DatabaseConnection.obtenirConnexion();
             PreparedStatement requetePreparee = connexion.prepareStatement(requeteSql);
             ResultSet resultat = requetePreparee.executeQuery()) {

            return resultat.next() ? resultat.getBigDecimal("total") : BigDecimal.ZERO;
        }
    }

    private Fournisseur construireFournisseurDepuisResultat(ResultSet resultat) throws SQLException {
        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setIdFournisseur(resultat.getInt("idFournisseur"));
        fournisseur.setNomComplet(resultat.getString("nomComplet"));
        fournisseur.setTelephone(resultat.getString("telephone"));
        fournisseur.setAdresse(resultat.getString("adresse"));
        fournisseur.setEmail(resultat.getString("email"));

        try {
            Timestamp dateCreation = resultat.getTimestamp("dateCreation");
            if (dateCreation != null) {
                fournisseur.setDateCreation(dateCreation.toLocalDateTime());
            }
        } catch (Exception e) {
            // Ignorer les erreurs de format de date SQLite
        }

        BigDecimal mDette = resultat.getBigDecimal("montantTotalDette");
        fournisseur.setMontantTotalDette(mDette != null ? mDette : BigDecimal.ZERO);

        BigDecimal mVerse = resultat.getBigDecimal("montantTotalVerse");
        fournisseur.setMontantTotalVerse(mVerse != null ? mVerse : BigDecimal.ZERO);

        try {
            Timestamp dateDerniereOperation = resultat.getTimestamp("dateDerniereOperation");
            if (dateDerniereOperation != null) {
                fournisseur.setDateDerniereOperation(dateDerniereOperation.toLocalDateTime());
            }
        } catch (Exception e) {
            // Ignorer les erreurs de format de date SQLite
        }

        return fournisseur;
    }
}
