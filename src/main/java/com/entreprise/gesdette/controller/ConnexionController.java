package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.dao.UtilisateurDao;
import com.entreprise.gesdette.model.Utilisateur;
import com.entreprise.gesdette.util.SessionUtilisateur;
import com.entreprise.gesdette.Main;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.sql.SQLException;

public class ConnexionController {

    @FXML private VBox blocFormulaireConnexion;
    @FXML private VBox blocMotDePasseOublie;
    @FXML private TextField champLogin;
    @FXML private PasswordField champMotDePasse;
    @FXML private TextField champMotDePasseVisible;
    @FXML private Button boutonToggleMotDePasse;
    @FXML private Label libelleErreurConnexion;

    private final UtilisateurDao utilisateurDao = new UtilisateurDao();
    private boolean estMotDePasseAffoche = false;

    @FXML
    private void initialize() {
        if (champMotDePasseVisible != null && champMotDePasse != null) {
            champMotDePasseVisible.textProperty().bindBidirectional(champMotDePasse.textProperty());
        }
    }

    @FXML
    private void gererBasculerMotDePasse() {
        estMotDePasseAffoche = !estMotDePasseAffoche;
        if (estMotDePasseAffoche) {
            champMotDePasse.setVisible(false);
            champMotDePasse.setManaged(false);
            champMotDePasseVisible.setVisible(true);
            champMotDePasseVisible.setManaged(true);
            boutonToggleMotDePasse.setText("🙈");
        } else {
            champMotDePasseVisible.setVisible(false);
            champMotDePasseVisible.setManaged(false);
            champMotDePasse.setVisible(true);
            champMotDePasse.setManaged(true);
            boutonToggleMotDePasse.setText("👁");
        }
    }

    @FXML
    private void gererClicSeConnecter() {
        String loginSaisi = champLogin.getText() == null ? "" : champLogin.getText().trim();
        String motDePasseSaisi = champMotDePasse.getText() == null ? "" : champMotDePasse.getText();

        if (loginSaisi.isEmpty() || motDePasseSaisi.isEmpty()) {
            afficherErreur("Veuillez renseigner votre identifiant et votre mot de passe.");
            return;
        }

        try {
            Utilisateur utilisateurAuthentifie = utilisateurDao.authentifier(loginSaisi, motDePasseSaisi);
            if (utilisateurAuthentifie == null) {
                afficherErreur("Identifiant ou mot de passe incorrect.");
                return;
            }

            SessionUtilisateur.demarrerSession(utilisateurAuthentifie);

            if (utilisateurAuthentifie.isMotDePasseTemporaire()) {
                Main.afficherEcranChangementMotDePasse();
            } else {
                Main.afficherApplicationPrincipale();
            }
        } catch (SQLException erreurBaseDeDonnees) {
            afficherErreur("Impossible de contacter la base de données. Vérifiez la connexion réseau.");
        } catch (IOException erreurChargementEcran) {
            afficherErreur("Erreur inattendue lors du chargement de l'application.");
        }
    }

    @FXML
    private void gererClicMotDePasseOublie() {
        blocFormulaireConnexion.setVisible(false);
        blocFormulaireConnexion.setManaged(false);
        blocMotDePasseOublie.setVisible(true);
        blocMotDePasseOublie.setManaged(true);
    }

    @FXML
    private void gererClicRetourConnexion() {
        blocMotDePasseOublie.setVisible(false);
        blocMotDePasseOublie.setManaged(false);
        blocFormulaireConnexion.setVisible(true);
        blocFormulaireConnexion.setManaged(true);
    }

    private void afficherErreur(String messageErreur) {
        libelleErreurConnexion.setText(messageErreur);
        libelleErreurConnexion.setVisible(true);
        libelleErreurConnexion.setManaged(true);
    }
}
