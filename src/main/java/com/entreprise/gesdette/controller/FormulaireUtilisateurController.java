package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.dao.UtilisateurDao;
import com.entreprise.gesdette.model.Utilisateur;
import com.entreprise.gesdette.util.FenetreModaleUtil;
import com.entreprise.gesdette.util.MotDePasseUtil;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.sql.SQLException;

public class FormulaireUtilisateurController {

    @FXML private TextField champNom;
    @FXML private TextField champPrenom;
    @FXML private TextField champLogin;
    @FXML private ComboBox<String> listeDeroulanteRole;
    @FXML private Label libelleErreurFormulaire;

    private final UtilisateurDao utilisateurDao = new UtilisateurDao();

    @FXML
    private void initialize() {
        listeDeroulanteRole.setItems(FXCollections.observableArrayList("Utilisateur standard", "Administrateur"));
        listeDeroulanteRole.getSelectionModel().selectFirst();
    }

    @FXML
    private void gererClicCreer() {
        String nom = valeurNettoyee(champNom);
        String prenom = valeurNettoyee(champPrenom);
        String login = valeurNettoyee(champLogin);

        if (nom.isEmpty() || prenom.isEmpty() || login.isEmpty()) {
            afficherErreur("Tous les champs sont obligatoires.");
            return;
        }

        try {
            Utilisateur nouvelUtilisateur = new Utilisateur();
            nouvelUtilisateur.setNom(nom);
            nouvelUtilisateur.setPrenom(prenom);
            nouvelUtilisateur.setLogin(login);
            nouvelUtilisateur.setRole("Administrateur".equals(listeDeroulanteRole.getValue()) ? "ADMIN" : "STANDARD");

            String motDePasseInitial = MotDePasseUtil.genererMotDePasseTemporaire();
            utilisateurDao.creer(nouvelUtilisateur, motDePasseInitial);

            afficherMotDePasseInitial(login, motDePasseInitial);
            fermerFenetre();
        } catch (SQLException erreurBaseDeDonnees) {
            afficherErreur("Impossible de créer le compte (identifiant déjà utilisé ?).");
        }
    }

    private void afficherMotDePasseInitial(String login, String motDePasseInitial) {
        // Le login n'est plus mis dans le header (largeur fixe, texte tronqué/débordant
        // si le login est long) : il est affiché avec le mot de passe dans le contenu,
        // qui gère correctement le retour à la ligne.
        Alert boiteInformation = new Alert(Alert.AlertType.INFORMATION);
        boiteInformation.setTitle("Compte créé");
        boiteInformation.setHeaderText("Mot de passe temporaire généré");
        boiteInformation.setContentText("Identifiant : " + login
                + "\nMot de passe temporaire : " + motDePasseInitial
                + "\n\nCommuniquez ces informations à l'utilisateur. Il devra changer ce mot de passe à sa première connexion.");
        boiteInformation.getDialogPane().setMinWidth(420);
        boiteInformation.getDialogPane().setPrefWidth(420);
        FenetreModaleUtil.afficherAlerte(boiteInformation);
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
        ((javafx.stage.Stage) champNom.getScene().getWindow()).close();
    }
}
