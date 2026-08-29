package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.dao.ParametreDao;
import com.entreprise.gesdette.dao.UtilisateurDao;
import com.entreprise.gesdette.model.ParametresApplication;
import com.entreprise.gesdette.model.Utilisateur;
import com.entreprise.gesdette.util.FormatteurMontant;
import com.entreprise.gesdette.util.MotDePasseUtil;
import com.entreprise.gesdette.util.SessionUtilisateur;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.SQLException;

public class ParametresController {

    @FXML private Label libelleNomUtilisateur;
    @FXML private Label libelleIdentifiantUtilisateur;
    @FXML private Label libelleRoleUtilisateur;
    
    @FXML private PasswordField champAncienMotDePasse;
    @FXML private PasswordField champNouveauMotDePasse;
    @FXML private PasswordField champConfirmationMotDePasse;
    @FXML private Label libelleMessageMotDePasse;
    
    @FXML private TextField champNomEntreprise;
    @FXML private TextField champDevise;
    @FXML private Label libelleMessageEntreprise;

    private final UtilisateurDao utilisateurDao = new UtilisateurDao();
    private final ParametreDao parametreDao = new ParametreDao();

    @FXML
    private void initialize() {
        Utilisateur utilisateur = SessionUtilisateur.getUtilisateurConnecte();
        if (utilisateur != null) {
            libelleNomUtilisateur.setText(utilisateur.getNomComplet() == null || utilisateur.getNomComplet().trim().isEmpty() ? "Administrateur" : utilisateur.getNomComplet());
            libelleIdentifiantUtilisateur.setText(utilisateur.getLogin() == null ? "admin" : utilisateur.getLogin());
            libelleRoleUtilisateur.setText(utilisateur.isAdministrateur() ? "Administrateur Système" : "Utilisateur Standard");
        } else {
            libelleNomUtilisateur.setText("Administrateur");
            libelleIdentifiantUtilisateur.setText("admin");
            libelleRoleUtilisateur.setText("Administrateur Système");
        }

        chargerParametresEntreprise();
    }

    private void chargerParametresEntreprise() {
        try {
            ParametresApplication parametres = parametreDao.charger();
            if (champNomEntreprise != null) champNomEntreprise.setText(parametres.getNomEntreprise());
            if (champDevise != null) champDevise.setText(parametres.getDevise());
        } catch (SQLException erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
            if (champNomEntreprise != null) champNomEntreprise.setText("GesDette Enterprise");
            if (champDevise != null) champDevise.setText("FCFA");
        }
    }

    @FXML
    private void gererChangerMotDePasse() {
        String nouveau = champNouveauMotDePasse.getText();
        String confirmation = champConfirmationMotDePasse.getText();

        String erreurComplexite = MotDePasseUtil.validerComplexite(nouveau);
        if (erreurComplexite != null) {
            afficherMessageMotDePasse(erreurComplexite, true);
            return;
        }
        if (!nouveau.equals(confirmation)) {
            afficherMessageMotDePasse("Les deux mots de passe ne correspondent pas.", true);
            return;
        }

        try {
            Utilisateur utilisateur = SessionUtilisateur.getUtilisateurConnecte();
            if (utilisateur != null) {
                utilisateurDao.changerMotDePasse(utilisateur.getIdUtilisateur(), nouveau);
                champNouveauMotDePasse.clear();
                champConfirmationMotDePasse.clear();
                if (champAncienMotDePasse != null) champAncienMotDePasse.clear();
                afficherMessageMotDePasse("Mot de passe modifié avec succès !", false);
            }
        } catch (SQLException e) {
            afficherMessageMotDePasse("Erreur lors du changement de mot de passe.", true);
        }
    }

    @FXML
    private void gererEnregistrerEntreprise() {
        String nomEntreprise = champNomEntreprise.getText() == null ? "" : champNomEntreprise.getText().trim();
        String devise = champDevise.getText() == null ? "" : champDevise.getText().trim();

        if (nomEntreprise.isEmpty() || devise.isEmpty()) {
            afficherMessageEntreprise("Le nom de l'entreprise et la devise sont obligatoires.", true);
            return;
        }

        try {
            parametreDao.enregistrer(nomEntreprise, devise);
            FormatteurMontant.definirDevise(devise);
            afficherMessageEntreprise("Paramètres d'entreprise enregistrés.", false);
        } catch (SQLException erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
            afficherMessageEntreprise("Impossible d'enregistrer les paramètres.", true);
        }
    }

    private void afficherMessageEntreprise(String message, boolean estErreur) {
        if (libelleMessageEntreprise != null) {
            libelleMessageEntreprise.setText(message);
            libelleMessageEntreprise.setStyle(estErreur ? "-fx-text-fill: #EF4444;" : "-fx-text-fill: #10B981;");
            libelleMessageEntreprise.setVisible(true);
            libelleMessageEntreprise.setManaged(true);
        }
    }

    private void afficherMessageMotDePasse(String message, boolean estErreur) {
        if (libelleMessageMotDePasse != null) {
            libelleMessageMotDePasse.setText(message);
            libelleMessageMotDePasse.setStyle(estErreur ? "-fx-text-fill: #EF4444;" : "-fx-text-fill: #10B981;");
            libelleMessageMotDePasse.setVisible(true);
            libelleMessageMotDePasse.setManaged(true);
        }
    }
}
