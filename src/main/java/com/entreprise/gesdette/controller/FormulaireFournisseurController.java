package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.dao.FournisseurDao;
import com.entreprise.gesdette.dao.OperationFournisseurDao;
import com.entreprise.gesdette.model.Fournisseur;
import com.entreprise.gesdette.model.LigneProduit;
import com.entreprise.gesdette.model.OperationFournisseur;
import com.entreprise.gesdette.model.Utilisateur;
import com.entreprise.gesdette.util.FormatteurMontant;
import com.entreprise.gesdette.util.SessionUtilisateur;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FormulaireFournisseurController {

    @FXML private Label libelleTitreFormulaire;
    @FXML private TextField champNomComplet;
    @FXML private TextField champTelephone;
    @FXML private TextField champAdresse;
    @FXML private TextField champEmail;
    @FXML private GridPane grilleProduits;
    @FXML private Label libelleErreurFormulaire;
    @FXML private Label libelleTotalPanier;

    private final FournisseurDao fournisseurDao = new FournisseurDao();
    private final OperationFournisseurDao operationFournisseurDao = new OperationFournisseurDao();
    private Fournisseur fournisseurEnCoursDeModification;

    private final List<LigneProduitFournisseur> lignesProduits = new ArrayList<>();
    private int indexLigneSuivante = 1;

    private static class LigneProduitFournisseur {
        private final TextField champNomProduit = new TextField();
        private final TextField champPrixUnitaire = new TextField();
        private final TextField champQuantite = new TextField();
        private final Label libelleMontant = new Label("0");
        private final Button boutonSupprimer = new Button("✕");
    }

    @FXML
    private void initialize() {
        ajouterNouvelleLigneProduit();
    }

    public void initialiserAvecFournisseur(Fournisseur fournisseurAModifier) {
        this.fournisseurEnCoursDeModification = fournisseurAModifier;
        if (fournisseurAModifier != null) {
            libelleTitreFormulaire.setText("Modifier le fournisseur");
            champNomComplet.setText(fournisseurAModifier.getNomComplet());
            champTelephone.setText(fournisseurAModifier.getTelephone());
            champAdresse.setText(fournisseurAModifier.getAdresse());
            champEmail.setText(fournisseurAModifier.getEmail());
        }
    }

    @FXML
    private void gererClicAjouterLigne() {
        ajouterNouvelleLigneProduit();
    }

    private void ajouterNouvelleLigneProduit() {
        LigneProduitFournisseur ligne = new LigneProduitFournisseur();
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

    private void supprimerLigneProduit(LigneProduitFournisseur ligne) {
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
        for (LigneProduitFournisseur ligne : lignesProduits) {
            try {
                String prixTxt = valeurNettoyee(ligne.champPrixUnitaire).replaceAll("\\s+", "");
                String qteTxt = valeurNettoyee(ligne.champQuantite).replaceAll("\\s+", "");
                BigDecimal prix = new BigDecimal(prixTxt);
                int quantite = Integer.parseInt(qteTxt);
                if (prix.signum() > 0 && quantite > 0) {
                    BigDecimal montantLigne = prix.multiply(BigDecimal.valueOf(quantite));
                    total = total.add(montantLigne);
                    ligne.libelleMontant.setText(FormatteurMontant.formaterMontant(montantLigne));
                } else {
                    ligne.libelleMontant.setText("0");
                }
            } catch (Exception e) {
                ligne.libelleMontant.setText("0");
            }
        }
        libelleTotalPanier.setText(FormatteurMontant.formaterMontant(total));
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
            int idFournisseur;
            if (fournisseurEnCoursDeModification == null) {
                Fournisseur nouveauFournisseur = new Fournisseur();
                remplirFournisseurDepuisFormulaire(nouveauFournisseur);
                idFournisseur = fournisseurDao.creer(nouveauFournisseur);
            } else {
                remplirFournisseurDepuisFormulaire(fournisseurEnCoursDeModification);
                fournisseurDao.modifier(fournisseurEnCoursDeModification);
                idFournisseur = fournisseurEnCoursDeModification.getIdFournisseur();
            }

            enregistrerOperationInitiale(idFournisseur);
            fermerFenetre();
        } catch (SQLException erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
            afficherErreur("Impossible d'enregistrer le fournisseur. Réessayez.");
        }
    }

    private void enregistrerOperationInitiale(int idFournisseur) throws SQLException {
        if (idFournisseur <= 0) return;
        List<LigneProduit> lignesValides = new ArrayList<>();
        for (LigneProduitFournisseur ligne : lignesProduits) {
            String nomProduit = valeurNettoyee(ligne.champNomProduit);
            if (nomProduit.isEmpty()) continue;
            try {
                String prixTxt = valeurNettoyee(ligne.champPrixUnitaire).replaceAll("\\s+", "");
                String qteTxt = valeurNettoyee(ligne.champQuantite).replaceAll("\\s+", "");
                BigDecimal prix = new BigDecimal(prixTxt);
                int quantite = Integer.parseInt(qteTxt);
                if (prix.signum() > 0 && quantite > 0) {
                    lignesValides.add(new LigneProduit(nomProduit, prix, quantite));
                }
            } catch (Exception ignore) {}
        }

        if (!lignesValides.isEmpty()) {
            Utilisateur u = SessionUtilisateur.getUtilisateurConnecte();
            int idUtilisateur = (u != null) ? u.getIdUtilisateur() : 1;

            OperationFournisseur op = new OperationFournisseur();
            op.setIdFournisseur(idFournisseur);
            op.setDateOperation(LocalDateTime.now());
            op.setIdUtilisateur(idUtilisateur);
            op.setLignesProduits(lignesValides);
            operationFournisseurDao.enregistrerOperationProduit(op);
        }
    }

    private void remplirFournisseurDepuisFormulaire(Fournisseur fournisseur) {
        fournisseur.setNomComplet(valeurNettoyee(champNomComplet));
        fournisseur.setTelephone(valeurNettoyee(champTelephone));
        fournisseur.setAdresse(valeurNettoyee(champAdresse));
        fournisseur.setEmail(valeurNettoyee(champEmail));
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
