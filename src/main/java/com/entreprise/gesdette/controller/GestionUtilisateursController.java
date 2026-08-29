package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.dao.UtilisateurDao;
import com.entreprise.gesdette.model.Utilisateur;
import com.entreprise.gesdette.util.FenetreModaleUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;

import java.sql.SQLException;
import java.util.List;

public class GestionUtilisateursController {

    @FXML private TableView<Utilisateur> tableauUtilisateurs;
    @FXML private TableColumn<Utilisateur, String> colonneNom;
    @FXML private TableColumn<Utilisateur, String> colonneLogin;
    @FXML private TableColumn<Utilisateur, String> colonneRole;
    @FXML private TableColumn<Utilisateur, String> colonneStatut;
    @FXML private TableColumn<Utilisateur, Void> colonneActions;

    private final UtilisateurDao utilisateurDao = new UtilisateurDao();
    private final ObservableList<Utilisateur> listeUtilisateursAffichee = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        configurerColonnes();

        Label placeholder = new Label("Aucun utilisateur trouvé.");
        placeholder.setStyle("-fx-text-fill: #939CB3; -fx-font-size: 13.5px; -fx-padding: 30;");
        tableauUtilisateurs.setPlaceholder(placeholder);

        chargerListeUtilisateurs();
    }

    private void configurerColonnes() {
        colonneNom.setCellValueFactory(new PropertyValueFactory<>("nomComplet"));
        colonneLogin.setCellValueFactory(new PropertyValueFactory<>("login"));

        colonneRole.setCellValueFactory(donnees ->
                new javafx.beans.property.SimpleStringProperty(
                        donnees.getValue().isAdministrateur() ? "Administrateur" : "Utilisateur standard"));

        colonneStatut.setCellValueFactory(donnees ->
                new javafx.beans.property.SimpleStringProperty(
                        donnees.getValue().isActif() ? "Actif" : "Désactivé"));
        colonneStatut.setCellFactory(colonne -> creerCelluleBadgeStatut());

        colonneActions.setCellFactory(colonne -> creerCelluleActions());

        tableauUtilisateurs.setItems(listeUtilisateursAffichee);
    }

    private TableCell<Utilisateur, String> creerCelluleBadgeStatut() {
        return new TableCell<>() {
            @Override
            protected void updateItem(String statut, boolean estVide) {
                super.updateItem(statut, estVide);
                if (estVide || statut == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(statut);
                badge.getStyleClass().add("badge");
                badge.getStyleClass().add("Actif".equals(statut) ? "badgeSolde" : "badgeEnCours");
                setGraphic(badge);
            }
        };
    }

    private TableCell<Utilisateur, Void> creerCelluleActions() {
        return new TableCell<>() {
            private final Button boutonReinitialiser = new Button("Réinitialiser le mot de passe");
            private final Button boutonBasculerStatut = new Button();
            private final HBox conteneurBoutons = new HBox(6, boutonReinitialiser, boutonBasculerStatut);

            {
                boutonReinitialiser.getStyleClass().add("boutonActionTableau");
                boutonBasculerStatut.getStyleClass().add("boutonActionTableau");

                boutonReinitialiser.setOnAction(evenement -> {
                    Utilisateur utilisateur = getTableView().getItems().get(getIndex());
                    reinitialiserMotDePasse(utilisateur);
                });
                boutonBasculerStatut.setOnAction(evenement -> {
                    Utilisateur utilisateur = getTableView().getItems().get(getIndex());
                    basculerStatutActif(utilisateur);
                });
            }

            @Override
            protected void updateItem(Void valeur, boolean estVide) {
                super.updateItem(valeur, estVide);
                if (estVide) {
                    setGraphic(null);
                    return;
                }
                Utilisateur utilisateur = getTableView().getItems().get(getIndex());
                boutonBasculerStatut.setText(utilisateur.isActif() ? "Désactiver" : "Activer");
                setGraphic(conteneurBoutons);
            }
        };
    }

    private void chargerListeUtilisateurs() {
        try {
            List<Utilisateur> utilisateurs = utilisateurDao.listerTous();
            listeUtilisateursAffichee.setAll(utilisateurs);
        } catch (SQLException erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
        }
    }

    @FXML
    private void gererClicAjouterUtilisateur() {
        FenetreModaleUtil.ouvrirFormulaireUtilisateur();
        chargerListeUtilisateurs();
    }

    private void reinitialiserMotDePasse(Utilisateur utilisateur) {
        Alert boiteConfirmation = new Alert(Alert.AlertType.CONFIRMATION);
        boiteConfirmation.setTitle("Réinitialiser le mot de passe");
        boiteConfirmation.setHeaderText("Réinitialiser le mot de passe de " + utilisateur.getNomComplet() + " ?");
        boiteConfirmation.setContentText("Un nouveau mot de passe temporaire sera généré. L'utilisateur devra le changer à sa prochaine connexion.");

        FenetreModaleUtil.afficherAlerte(boiteConfirmation).ifPresent(reponse -> {
            if (reponse == ButtonType.OK) {
                try {
                    String motDePasseTemporaire = utilisateurDao.reinitialiserMotDePasse(utilisateur.getIdUtilisateur());

                    Alert boiteResultat = new Alert(Alert.AlertType.INFORMATION);
                    boiteResultat.setTitle("Mot de passe réinitialisé");
                    boiteResultat.setHeaderText("Nouveau mot de passe temporaire pour " + utilisateur.getLogin());
                    boiteResultat.setContentText(motDePasseTemporaire
                            + "\n\nCommuniquez ce mot de passe à l'utilisateur. Il devra le changer à sa prochaine connexion.");
                    FenetreModaleUtil.afficherAlerte(boiteResultat);

                    chargerListeUtilisateurs();
                } catch (SQLException erreurBaseDeDonnees) {
                    erreurBaseDeDonnees.printStackTrace();
                }
            }
        });
    }

    private void basculerStatutActif(Utilisateur utilisateur) {
        try {
            utilisateurDao.modifierStatutActif(utilisateur.getIdUtilisateur(), !utilisateur.isActif());
            chargerListeUtilisateurs();
        } catch (SQLException erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
        }
    }
}
