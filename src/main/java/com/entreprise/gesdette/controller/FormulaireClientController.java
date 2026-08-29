package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.dao.ClientDao;
import com.entreprise.gesdette.model.Client;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class FormulaireClientController {

    @FXML private Label libelleTitreFormulaire;
    @FXML private TextField champNomComplet;
    @FXML private TextField champTelephone;
    @FXML private TextField champAdresse;
    @FXML private TextField champEmail;
    @FXML private GridPane grilleProduits;
    @FXML private Label libelleErreurFormulaire;
    @FXML private Label libelleTotalPanier;

    private final ClientDao clientDao = new ClientDao();
    private Client clientEnCoursDeModification;
    private final List<LigneProduitClient> lignesProduits = new ArrayList<>();
    private int indexLigneSuivante = 1;

    private static class LigneProduitClient {
        private final TextField champNomProduit = new TextField();
        private final TextField champPrixUnitaire = new TextField();
        private final TextField champQuantite = new TextField();
        private final Label libelleMontant = new Label("0");
        private final Button boutonSupprimer = new Button("×");
    }

    @FXML
    private void initialize() {
        ajouterNouvelleLigneProduit();
    }

    public void initialiserAvecClient(Client clientAModifier) {
        this.clientEnCoursDeModification = clientAModifier;
        if (clientAModifier != null) {
            libelleTitreFormulaire.setText("Modifier le client");
            champNomComplet.setText(clientAModifier.getNomComplet());
            champTelephone.setText(clientAModifier.getTelephone());
            champAdresse.setText(clientAModifier.getAdresse());
            champEmail.setText(clientAModifier.getEmail());
        }
    }

    @FXML
    private void gererClicAjouterLigne() {
        ajouterNouvelleLigneProduit();
    }

    private void ajouterNouvelleLigneProduit() {
        LigneProduitClient ligne = new LigneProduitClient();
        ligne.champNomProduit.setPromptText("Nom du produit");
        ligne.champPrixUnitaire.setPromptText("Prix");
        ligne.champQuantite.setPromptText("Qté");
        ligne.champNomProduit.getStyleClass().add("champSaisiePanier");
        ligne.champPrixUnitaire.getStyleClass().add("champSaisiePanier");
        ligne.champQuantite.getStyleClass().add("champSaisiePanier");
        ligne.libelleMontant.getStyleClass().add("montantLignePanier");
        ligne.boutonSupprimer.getStyleClass().add("boutonSupprimerLigne");

        ligne.champPrixUnitaire.textProperty().addListener((obs, oldValue, newValue) -> recalculerTotaux());
        ligne.champQuantite.textProperty().addListener((obs, oldValue, newValue) -> recalculerTotaux());
        ligne.boutonSupprimer.setOnAction(e -> supprimerLigneProduit(ligne));

        int ligneCourante = indexLigneSuivante++;
        grilleProduits.add(ligne.champNomProduit, 0, ligneCourante);
        grilleProduits.add(ligne.champPrixUnitaire, 1, ligneCourante);
        grilleProduits.add(ligne.champQuantite, 2, ligneCourante);
        grilleProduits.add(ligne.libelleMontant, 3, ligneCourante);
        grilleProduits.add(ligne.boutonSupprimer, 4, ligneCourante);

        lignesProduits.add(ligne);
        recalculerTotaux();
    }

    private void supprimerLigneProduit(LigneProduitClient ligne) {
        grilleProduits.getChildren().removeAll(
                ligne.champNomProduit,
                ligne.champPrixUnitaire,
                ligne.champQuantite,
                ligne.libelleMontant,
                ligne.boutonSupprimer
        );
        lignesProduits.remove(ligne);
        recalculerTotaux();
    }

    private void recalculerTotaux() {
        BigDecimal total = BigDecimal.ZERO;
        for (LigneProduitClient ligne : lignesProduits) {
            try {
                BigDecimal prix = new BigDecimal(valeurNettoyee(ligne.champPrixUnitaire).replace(" ", ""));
                int quantite = Integer.parseInt(valeurNettoyee(ligne.champQuantite));
                if (prix.signum() > 0 && quantite > 0) {
                    total = total.add(prix.multiply(BigDecimal.valueOf(quantite)));
                    ligne.libelleMontant.setText(String.format("%,.0f", prix.multiply(BigDecimal.valueOf(quantite)).doubleValue()));
                } else {
                    ligne.libelleMontant.setText("0");
                }
            } catch (Exception e) {
                ligne.libelleMontant.setText("0");
            }
        }
        libelleTotalPanier.setText(String.format("%,.0f", total.doubleValue()));
    }

    @FXML
    private void gererClicEnregistrer() {
        String nomComplet = valeurNettoyee(champNomComplet);
        String telephone = valeurNettoyee(champTelephone);

        if (nomComplet.isEmpty() || telephone.isEmpty()) {
            afficherErreur("Le nom complet et le téléphone sont obligatoires.");
            return;
        }

        try {
            int idClient;
            if (clientEnCoursDeModification == null) {
                Client nouveauClient = new Client();
                remplirClientDepuisFormulaire(nouveauClient);
                idClient = clientDao.creer(nouveauClient);
            } else {
                remplirClientDepuisFormulaire(clientEnCoursDeModification);
                clientDao.modifier(clientEnCoursDeModification);
                idClient = clientEnCoursDeModification.getIdClient();
            }

            enregistrerOperationInitiale(idClient);
            fermerFenetre();
        } catch (SQLException erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
            afficherErreur("Impossible d'enregistrer le client. Réessayez.");
        }
    }

    private void enregistrerOperationInitiale(int idClient) throws SQLException {
        if (idClient <= 0) return;
        List<com.entreprise.gesdette.model.LigneProduit> lignesValides = new ArrayList<>();
        for (LigneProduitClient ligne : lignesProduits) {
            String nomProduit = valeurNettoyee(ligne.champNomProduit);
            if (nomProduit.isEmpty()) continue;
            try {
                String prixTxt = valeurNettoyee(ligne.champPrixUnitaire).replaceAll("\\s+", "");
                String qteTxt = valeurNettoyee(ligne.champQuantite).replaceAll("\\s+", "");
                BigDecimal prix = new BigDecimal(prixTxt);
                int quantite = Integer.parseInt(qteTxt);
                if (prix.signum() > 0 && quantite > 0) {
                    lignesValides.add(new com.entreprise.gesdette.model.LigneProduit(nomProduit, prix, quantite));
                }
            } catch (Exception ignore) {}
        }

        if (!lignesValides.isEmpty()) {
            com.entreprise.gesdette.model.Utilisateur u = com.entreprise.gesdette.util.SessionUtilisateur.getUtilisateurConnecte();
            int idUtilisateur = (u != null) ? u.getIdUtilisateur() : 1;

            com.entreprise.gesdette.model.OperationClient op = new com.entreprise.gesdette.model.OperationClient();
            op.setIdClient(idClient);
            op.setDateOperation(java.time.LocalDateTime.now());
            op.setIdUtilisateur(idUtilisateur);
            op.setLignesProduits(lignesValides);
            new com.entreprise.gesdette.dao.OperationClientDao().enregistrerOperationProduit(op);
        }
    }

    private void remplirClientDepuisFormulaire(Client client) {
        client.setNomComplet(valeurNettoyee(champNomComplet));
        client.setTelephone(valeurNettoyee(champTelephone));
        client.setAdresse(valeurNettoyee(champAdresse));
        client.setEmail(valeurNettoyee(champEmail));
    }

    @FXML
    private void gererClicAnnuler() {
        fermerFenetre();
    }

    private String valeurNettoyee(TextField champ) {
        return champ.getText() == null ? "" : champ.getText().trim();
    }

    private void afficherErreur(String message) {
        libelleErreurFormulaire.setText(message);
        libelleErreurFormulaire.setVisible(true);
        libelleErreurFormulaire.setManaged(true);
    }

    private void fermerFenetre() {
        ((javafx.stage.Stage) champNomComplet.getScene().getWindow()).close();
    }
}
