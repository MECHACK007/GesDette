package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.Main;
import com.entreprise.gesdette.dao.UtilisateurDao;
import com.entreprise.gesdette.util.MotDePasseUtil;
import com.entreprise.gesdette.util.SessionUtilisateur;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;
import java.sql.SQLException;

public class ChangementMotDePasseController {

    @FXML private PasswordField champNouveauMotDePasse;
    @FXML private TextField champNouveauMotDePasseVisible;
    @FXML private Button boutonToggleNouveau;

    @FXML private PasswordField champConfirmationMotDePasse;
    @FXML private TextField champConfirmationMotDePasseVisible;
    @FXML private Button boutonToggleConfirmation;

    @FXML private Label libelleErreurChangement;

    private final UtilisateurDao utilisateurDao = new UtilisateurDao();

    private boolean estNouveauVisible = false;
    private boolean estConfirmationVisible = false;

    @FXML
    private void initialize() {
        if (champNouveauMotDePasseVisible != null && champNouveauMotDePasse != null) {
            champNouveauMotDePasseVisible.textProperty().bindBidirectional(champNouveauMotDePasse.textProperty());
        }
        if (champConfirmationMotDePasseVisible != null && champConfirmationMotDePasse != null) {
            champConfirmationMotDePasseVisible.textProperty().bindBidirectional(champConfirmationMotDePasse.textProperty());
        }
    }

    @FXML
    private void gererToggleNouveau() {
        estNouveauVisible = !estNouveauVisible;
        if (estNouveauVisible) {
            champNouveauMotDePasse.setVisible(false);
            champNouveauMotDePasse.setManaged(false);
            champNouveauMotDePasseVisible.setVisible(true);
            champNouveauMotDePasseVisible.setManaged(true);
            boutonToggleNouveau.setText("🙈");
        } else {
            champNouveauMotDePasseVisible.setVisible(false);
            champNouveauMotDePasseVisible.setManaged(false);
            champNouveauMotDePasse.setVisible(true);
            champNouveauMotDePasse.setManaged(true);
            boutonToggleNouveau.setText("👁");
        }
    }

    @FXML
    private void gererToggleConfirmation() {
        estConfirmationVisible = !estConfirmationVisible;
        if (estConfirmationVisible) {
            champConfirmationMotDePasse.setVisible(false);
            champConfirmationMotDePasse.setManaged(false);
            champConfirmationMotDePasseVisible.setVisible(true);
            champConfirmationMotDePasseVisible.setManaged(true);
            boutonToggleConfirmation.setText("🙈");
        } else {
            champConfirmationMotDePasseVisible.setVisible(false);
            champConfirmationMotDePasseVisible.setManaged(false);
            champConfirmationMotDePasse.setVisible(true);
            champConfirmationMotDePasse.setManaged(true);
            boutonToggleConfirmation.setText("👁");
        }
    }

    @FXML
    private void gererClicValider() {
        String nouveauMotDePasse = champNouveauMotDePasse.getText();
        String confirmationMotDePasse = champConfirmationMotDePasse.getText();

        String erreurComplexite = MotDePasseUtil.validerComplexite(nouveauMotDePasse);
        if (erreurComplexite != null) {
            afficherErreur(erreurComplexite);
            return;
        }
        if (!nouveauMotDePasse.equals(confirmationMotDePasse)) {
            afficherErreur("Les deux mots de passe ne correspondent pas.");
            return;
        }

        try {
            int idUtilisateurConnecte = SessionUtilisateur.getUtilisateurConnecte().getIdUtilisateur();
            utilisateurDao.changerMotDePasse(idUtilisateurConnecte, nouveauMotDePasse);
            SessionUtilisateur.getUtilisateurConnecte().setMotDePasseTemporaire(false);
            Main.afficherApplicationPrincipale();
        } catch (SQLException erreurBaseDeDonnees) {
            afficherErreur("Impossible d'enregistrer le nouveau mot de passe. Réessayez.");
        } catch (IOException erreurChargementEcran) {
            afficherErreur("Erreur inattendue lors du chargement de l'application.");
        }
    }

    private void afficherErreur(String messageErreur) {
        libelleErreurChangement.setText(messageErreur);
        libelleErreurChangement.setVisible(true);
        libelleErreurChangement.setManaged(true);
    }
}
