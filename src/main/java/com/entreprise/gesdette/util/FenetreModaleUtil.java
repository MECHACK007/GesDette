package com.entreprise.gesdette.util;

import com.entreprise.gesdette.Main;
import com.entreprise.gesdette.controller.FormulaireClientController;
import com.entreprise.gesdette.controller.FormulaireFournisseurController;
import com.entreprise.gesdette.controller.FormulaireOperationController;
import com.entreprise.gesdette.model.Client;
import com.entreprise.gesdette.model.Fournisseur;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Optional;

/** Centralise l'ouverture des fenêtres modales (formulaires, popups). */
public class FenetreModaleUtil {

    private FenetreModaleUtil() {
    }

    public static void ouvrirFormulaireClient(Client clientAModifier) {
        try {
            FXMLLoader chargeurFxml = new FXMLLoader(FenetreModaleUtil.class.getResource("/fxml/formulaireClient.fxml"));
            Parent racine = chargeurFxml.load();

            FormulaireClientController controleur = chargeurFxml.getController();
            controleur.initialiserAvecClient(clientAModifier);

            afficherModale(racine, clientAModifier == null ? "Ajouter un client" : "Modifier le client");
        } catch (IOException erreurChargement) {
            erreurChargement.printStackTrace();
        }
    }

    public static void ouvrirFormulaireFournisseur(Fournisseur fournisseurAModifier) {
        try {
            FXMLLoader chargeurFxml = new FXMLLoader(FenetreModaleUtil.class.getResource("/fxml/formulaireFournisseur.fxml"));
            Parent racine = chargeurFxml.load();

            FormulaireFournisseurController controleur = chargeurFxml.getController();
            controleur.initialiserAvecFournisseur(fournisseurAModifier);

            afficherModale(racine, fournisseurAModifier == null ? "Ajouter un fournisseur" : "Modifier le fournisseur");
        } catch (IOException erreurChargement) {
            erreurChargement.printStackTrace();
        }
    }

    public static void ouvrirFormulaireUtilisateur() {
        try {
            FXMLLoader chargeurFxml = new FXMLLoader(FenetreModaleUtil.class.getResource("/fxml/formulaireUtilisateur.fxml"));
            Parent racine = chargeurFxml.load();
            afficherModale(racine, "Ajouter un utilisateur");
        } catch (IOException erreurChargement) {
            erreurChargement.printStackTrace();
        }
    }

    /**
     * Ouvre le formulaire "Ajouter opération". Si idTiersPreselectionne
     * vaut -1, l'utilisateur choisit le client/fournisseur dans le
     * formulaire ; sinon le tiers est pré-sélectionné (ouverture depuis
     * la fiche détail).
     */
    public static void ouvrirFormulaireOperation(boolean concerneUnClient, int idTiersPreselectionne) {
        try {
            FXMLLoader chargeurFxml = new FXMLLoader(FenetreModaleUtil.class.getResource("/fxml/formulaireOperation.fxml"));
            Parent racine = chargeurFxml.load();

            FormulaireOperationController controleur = chargeurFxml.getController();
            controleur.initialiser(concerneUnClient, idTiersPreselectionne);

            afficherModale(racine, "Ajouter une opération");
        } catch (Exception erreurChargement) {
            erreurChargement.printStackTrace();
        }
    }

    private static void afficherModale(Parent racine, String titre) {
        Stage fenetreModale = new Stage();
        fenetreModale.setTitle(titre);
        // Disallow resizing: modals must not be resizable by user
        fenetreModale.setResizable(false);
        fenetreModale.initModality(Modality.APPLICATION_MODAL);

        Stage fenetrePrincipale = Main.getFenetrePrincipale();
        if (fenetrePrincipale != null && fenetrePrincipale.isShowing()) {
            fenetreModale.initOwner(fenetrePrincipale);
        }

        javafx.scene.control.ScrollPane scroll = new javafx.scene.control.ScrollPane(racine);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("carteModaleContainer");
        Scene scene = new Scene(scroll);
        scene.getStylesheets().add(FenetreModaleUtil.class.getResource("/css/style.css").toExternalForm());
        fenetreModale.setScene(scene);
        fenetreModale.sizeToScene();
        fenetreModale.centerOnScreen();
        fenetreModale.setOnShown(event -> fenetreModale.centerOnScreen());

        fenetreModale.showAndWait();
    }

    /**
     * Affiche une boîte de dialogue / alerte (Alert) de façon fixe et centrée sur l'écran.
     */
    public static Optional<ButtonType> afficherAlerte(Alert alerte) {
        Stage fenetrePrincipale = Main.getFenetrePrincipale();
        if (fenetrePrincipale != null && fenetrePrincipale.isShowing()) {
            alerte.initOwner(fenetrePrincipale);
        }

        Stage fenetreAlerte = (Stage) alerte.getDialogPane().getScene().getWindow();
        if (fenetreAlerte != null) {
            fenetreAlerte.setResizable(false);
            fenetreAlerte.centerOnScreen();
            fenetreAlerte.setOnShown(event -> fenetreAlerte.centerOnScreen());
        }

        return alerte.showAndWait();
    }
}
