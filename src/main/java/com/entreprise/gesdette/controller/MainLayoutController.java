package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.Main;
import com.entreprise.gesdette.dao.ParametreDao;
import com.entreprise.gesdette.model.Utilisateur;
import com.entreprise.gesdette.util.FormatteurMontant;
import com.entreprise.gesdette.util.SessionUtilisateur;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.io.IOException;

/**
 * Coquille principale de l'application (sidebar + zone de contenu).
 * Fait office de routeur simple entre les différents écrans internes
 * (Tableau de bord, Clients, Fournisseurs, Paramètres, Utilisateurs).
 */
public class MainLayoutController {

    @FXML private StackPane zoneContenuPrincipal;
    @FXML private Button boutonNavTableauDeBord;
    @FXML private Button boutonNavClients;
    @FXML private Button boutonNavFournisseurs;
    @FXML private Button boutonNavRapports;
    @FXML private Button boutonNavParametres;
    @FXML private Button boutonNavUtilisateurs;
    @FXML private Button boutonNavAide;
    @FXML private Label libelleInitialesUtilisateur;
    @FXML private Label libelleNomUtilisateurConnecte;
    @FXML private Label libelleRoleUtilisateurConnecte;

    private static MainLayoutController instanceCourante;

    private final ParametreDao parametreDao = new ParametreDao();

    @FXML
    private void initialize() {
        instanceCourante = this;

        try {
            FormatteurMontant.definirDevise(parametreDao.charger().getDevise());
        } catch (Exception erreurChargementParametres) {
            erreurChargementParametres.printStackTrace();
        }

        Utilisateur utilisateurConnecte = SessionUtilisateur.getUtilisateurConnecte();
        if (utilisateurConnecte != null) {
            libelleNomUtilisateurConnecte.setText(utilisateurConnecte.getNomComplet());
            libelleRoleUtilisateurConnecte.setText(utilisateurConnecte.isAdministrateur() ? "Administrateur" : "Utilisateur");
            libelleInitialesUtilisateur.setText(calculerInitiales(utilisateurConnecte.getNomComplet()));
            if (boutonNavUtilisateurs != null) {
                boutonNavUtilisateurs.setVisible(utilisateurConnecte.isAdministrateur());
                boutonNavUtilisateurs.setManaged(utilisateurConnecte.isAdministrateur());
            }
        }

        afficherTableauDeBord();
    }

    public static MainLayoutController getInstance() {
        return instanceCourante;
    }

    @FXML
    private void gererClicTableauDeBord() {
        afficherTableauDeBord();
    }

    @FXML
    private void gererClicClients() {
        afficherListeClients();
    }

    @FXML
    private void gererClicFournisseurs() {
        afficherListeFournisseurs();
    }

    @FXML
    private void gererClicRapports() {
        afficherRapports();
    }

    @FXML
    private void gererClicParametres() {
        afficherParametres();
    }

    @FXML
    private void gererClicAide() {
        afficherAide();
    }

    @FXML
    private void gererClicUtilisateurs() {
        marquerBoutonActif(boutonNavUtilisateurs);
        chargerVue("/fxml/gestionUtilisateurs.fxml");
    }

    @FXML
    private void gererClicDeconnexion() {
        SessionUtilisateur.terminerSession();
        try {
            Main.afficherEcranConnexion();
        } catch (IOException erreurChargementEcran) {
            erreurChargementEcran.printStackTrace();
        }
    }

    public void afficherTableauDeBord() {
        marquerBoutonActif(boutonNavTableauDeBord);
        chargerVue("/fxml/tableauDeBord.fxml");
    }

    public void afficherListeClients() {
        marquerBoutonActif(boutonNavClients);
        chargerVue("/fxml/listeClients.fxml");
    }

    public void afficherListeFournisseurs() {
        marquerBoutonActif(boutonNavFournisseurs);
        chargerVue("/fxml/listeFournisseurs.fxml");
    }

    public void afficherRapports() {
        marquerBoutonActif(boutonNavRapports);
        chargerVue("/fxml/rapports.fxml");
    }

    public void afficherParametres() {
        marquerBoutonActif(boutonNavParametres);
        chargerVue("/fxml/parametres.fxml");
    }

    public void afficherAide() {
        marquerBoutonActif(boutonNavAide);
        chargerVue("/fxml/aide.fxml");
    }

    public void afficherDetailClient(int idClient) {
        marquerBoutonActif(boutonNavClients);
        DetailClientController controleur = (DetailClientController) chargerVue("/fxml/detailClient.fxml");
        if (controleur != null) {
            controleur.initialiserAvecClient(idClient);
        }
    }

    public void afficherDetailFournisseur(int idFournisseur) {
        marquerBoutonActif(boutonNavFournisseurs);
        DetailFournisseurController controleur = (DetailFournisseurController) chargerVue("/fxml/detailFournisseur.fxml");
        if (controleur != null) {
            controleur.initialiserAvecFournisseur(idFournisseur);
        }
    }

    private void marquerBoutonActif(Button boutonActif) {
        Button[] tousLesBoutons = new Button[] {
            boutonNavTableauDeBord, boutonNavClients, boutonNavFournisseurs, boutonNavRapports, boutonNavParametres, boutonNavUtilisateurs, boutonNavAide
        };
        for (Button b : tousLesBoutons) {
            if (b != null) {
                b.getStyleClass().remove("itemNavigationActif");
            }
        }
        if (boutonActif != null) {
            boutonActif.getStyleClass().add("itemNavigationActif");
        }
    }

    private Object chargerVue(String cheminFxml) {
        try {
            FXMLLoader chargeurFxml = new FXMLLoader(getClass().getResource(cheminFxml));
            Node vueChargee = chargeurFxml.load();
            zoneContenuPrincipal.getChildren().setAll(vueChargee);
            return chargeurFxml.getController();
        } catch (Exception erreurChargementVue) {
            erreurChargementVue.printStackTrace();
            return null;
        }
    }

    private String calculerInitiales(String nomComplet) {
        String[] partiesNom = nomComplet.trim().split("\\s+");
        StringBuilder initiales = new StringBuilder();
        for (String partie : partiesNom) {
            if (!partie.isEmpty() && initiales.length() < 2) {
                initiales.append(Character.toUpperCase(partie.charAt(0)));
            }
        }
        return initiales.toString();
    }
}
