package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.dao.FournisseurDao;
import com.entreprise.gesdette.model.Fournisseur;
import com.entreprise.gesdette.util.FormatteurMontant;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;

import java.sql.SQLException;
import java.util.List;

public class ListeFournisseursController {

    @FXML private Label libelleSousTitreListe;
    @FXML private TextField champRecherche;
    @FXML private TableView<Fournisseur> tableauFournisseurs;
    @FXML private TableColumn<Fournisseur, String> colonneNom;
    @FXML private TableColumn<Fournisseur, String> colonneDerniereOperation;
    @FXML private TableColumn<Fournisseur, String> colonneDetteTotale;
    @FXML private TableColumn<Fournisseur, String> colonneVerse;
    @FXML private TableColumn<Fournisseur, String> colonneResteAPayer;
    @FXML private TableColumn<Fournisseur, String> colonneStatut;
    @FXML private TableColumn<Fournisseur, Void> colonneActions;
    @FXML private HBox barrePaginationFournisseurs;
    @FXML private Button boutonPagePrecedenteFournisseurs;
    @FXML private Button boutonPageSuivanteFournisseurs;
    @FXML private Label libellePaginationNumeroFournisseurs;

    private static final int TAILLE_PAGE = 10;

    private final FournisseurDao fournisseurDao = new FournisseurDao();
    private final ObservableList<Fournisseur> listeFournisseursAffichee = FXCollections.observableArrayList();
    private List<Fournisseur> tousLesFournisseursCourants = new java.util.ArrayList<>();
    private int pageCourante = 0;

    @FXML
    private void initialize() {
        configurerColonnes();

        Label placeholder = new Label("Aucun fournisseur ne correspond à votre recherche.");
        placeholder.setStyle("-fx-text-fill: #939CB3; -fx-font-size: 13.5px; -fx-padding: 30;");
        tableauFournisseurs.setPlaceholder(placeholder);

        chargerListeFournisseurs();

        champRecherche.textProperty().addListener((observable, ancienneValeur, nouvelleValeur) -> rechercherFournisseurs(nouvelleValeur));
    }

    @FXML
    private void gererPagePrecedente() {
        if (pageCourante > 0) {
            afficherPage(pageCourante - 1);
        }
    }

    @FXML
    private void gererPageSuivante() {
        int totalPages = Math.max(1, (int) Math.ceil((double) tousLesFournisseursCourants.size() / TAILLE_PAGE));
        if (pageCourante < totalPages - 1) {
            afficherPage(pageCourante + 1);
        }
    }

    /** Découpe la liste complète en pages de {@link #TAILLE_PAGE} et affiche la page demandée. */
    private void afficherPage(int pageDemandee) {
        int total = tousLesFournisseursCourants.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / TAILLE_PAGE));
        pageCourante = Math.max(0, Math.min(pageDemandee, totalPages - 1));

        int debut = pageCourante * TAILLE_PAGE;
        int fin = Math.min(debut + TAILLE_PAGE, total);
        listeFournisseursAffichee.setAll(fin > debut ? tousLesFournisseursCourants.subList(debut, fin) : java.util.List.of());

        // La barre de pagination n'apparaît que si plus de 10 fournisseurs.
        boolean paginationNecessaire = totalPages > 1;
        if (barrePaginationFournisseurs != null) {
            barrePaginationFournisseurs.setVisible(paginationNecessaire);
            barrePaginationFournisseurs.setManaged(paginationNecessaire);
        }
        if (boutonPagePrecedenteFournisseurs != null) boutonPagePrecedenteFournisseurs.setDisable(pageCourante == 0);
        if (boutonPageSuivanteFournisseurs != null) boutonPageSuivanteFournisseurs.setDisable(pageCourante >= totalPages - 1);
        if (libellePaginationNumeroFournisseurs != null) libellePaginationNumeroFournisseurs.setText("Page " + (pageCourante + 1) + " / " + totalPages);
    }

    /** À appeler après tout rechargement de {@link #tousLesFournisseursCourants} : réaffiche depuis la page 1. */
    private void rafraichirPagination() {
        afficherPage(0);
    }

    private void configurerColonnes() {
        colonneNom.setCellValueFactory(new PropertyValueFactory<>("nomComplet"));
        colonneNom.setStyle("-fx-alignment: CENTER-LEFT; -fx-font-weight: bold;");

        colonneDerniereOperation.setCellValueFactory(donnees ->
                new javafx.beans.property.SimpleStringProperty(
                        FormatteurMontant.formaterDateHeure(donnees.getValue().getDateDerniereOperation())));
        colonneDerniereOperation.setStyle("-fx-alignment: CENTER;");

        colonneDetteTotale.setCellValueFactory(donnees ->
                new javafx.beans.property.SimpleStringProperty(
                        FormatteurMontant.formaterMontant(donnees.getValue().getMontantTotalDette())));
        colonneDetteTotale.setStyle("-fx-alignment: CENTER;");

        colonneVerse.setCellValueFactory(donnees ->
                new javafx.beans.property.SimpleStringProperty(
                        FormatteurMontant.formaterMontant(donnees.getValue().getMontantTotalVerse())));
        colonneVerse.setStyle("-fx-alignment: CENTER;");

        colonneResteAPayer.setCellValueFactory(donnees ->
                new javafx.beans.property.SimpleStringProperty(
                        FormatteurMontant.formaterMontant(donnees.getValue().getResteAPayer())));
        colonneResteAPayer.setStyle("-fx-alignment: CENTER; -fx-font-weight: bold;");

        colonneStatut.setCellValueFactory(donnees ->
                new javafx.beans.property.SimpleStringProperty(donnees.getValue().getStatut()));
        colonneStatut.setStyle("-fx-alignment: CENTER;");
        colonneStatut.setCellFactory(colonne -> creerCelluleBadgeStatut());

        colonneActions.setStyle("-fx-alignment: CENTER;");
        colonneActions.setCellFactory(colonne -> creerCelluleActions());

        tableauFournisseurs.setItems(listeFournisseursAffichee);
    }

    private TableCell<Fournisseur, String> creerCelluleBadgeStatut() {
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
                if ("Soldé".equals(statut)) {
                    badge.getStyleClass().add("badgeSolde");
                } else if ("En cours".equals(statut)) {
                    badge.getStyleClass().add("badgeEnCours");
                } else {
                    badge.getStyleClass().add("badgeNeutre");
                }
                setGraphic(badge);
                setAlignment(javafx.geometry.Pos.CENTER);
            }
        };
    }

    private TableCell<Fournisseur, Void> creerCelluleActions() {
        return new TableCell<>() {
            private final Button boutonVoir = new Button("Voir");
            private final Button boutonModifier = new Button("Modifier");
            private final Button boutonSupprimer = new Button("Supprimer");
            private final HBox conteneurBoutons = new HBox(6, boutonVoir, boutonModifier, boutonSupprimer);

            {
                conteneurBoutons.setAlignment(javafx.geometry.Pos.CENTER);
                boutonVoir.getStyleClass().add("boutonActionTableau");
                boutonModifier.getStyleClass().add("boutonActionTableau");
                boutonSupprimer.getStyleClass().addAll("boutonActionTableau", "boutonActionDanger");

                boutonVoir.setOnAction(evenement -> {
                    Fournisseur fournisseur = getTableView().getItems().get(getIndex());
                    MainLayoutController.getInstance().afficherDetailFournisseur(fournisseur.getIdFournisseur());
                });
                boutonModifier.setOnAction(evenement -> {
                    Fournisseur fournisseur = getTableView().getItems().get(getIndex());
                    ouvrirFormulaireFournisseur(fournisseur);
                });
                boutonSupprimer.setOnAction(evenement -> {
                    Fournisseur fournisseur = getTableView().getItems().get(getIndex());
                    confirmerEtSupprimerFournisseur(fournisseur);
                });
            }

            @Override
            protected void updateItem(Void valeur, boolean estVide) {
                super.updateItem(valeur, estVide);
                setGraphic(estVide ? null : conteneurBoutons);
                setAlignment(javafx.geometry.Pos.CENTER);
            }
        };
    }

    private void chargerListeFournisseurs() {
        try {
            List<Fournisseur> fournisseurs = fournisseurDao.listerTousAvecTotaux();
            tousLesFournisseursCourants = fournisseurs;
            mettreAJourSousTitre(fournisseurs);
            rafraichirPagination();
        } catch (SQLException erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
        }
    }

    private void rechercherFournisseurs(String motCleRecherche) {
        try {
            List<Fournisseur> fournisseurs = motCleRecherche == null || motCleRecherche.isBlank()
                    ? fournisseurDao.listerTousAvecTotaux()
                    : fournisseurDao.rechercherParNom(motCleRecherche);
            tousLesFournisseursCourants = fournisseurs;
            rafraichirPagination();
        } catch (SQLException erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
        }
    }

    private void mettreAJourSousTitre(List<Fournisseur> fournisseurs) {
        long nombreEnCours = fournisseurs.stream().filter(fournisseur -> !fournisseur.estSolde()).count();
        libelleSousTitreListe.setText(fournisseurs.size() + " fournisseurs enregistrés · " + nombreEnCours + " en cours");
    }

    @FXML
    private void gererClicAjouterFournisseur() {
        ouvrirFormulaireFournisseur(null);
    }

    @FXML
    private void gererClicAjouterOperation() {
        com.entreprise.gesdette.util.FenetreModaleUtil.ouvrirFormulaireOperation(false, -1);
        chargerListeFournisseurs();
    }

    private void ouvrirFormulaireFournisseur(Fournisseur fournisseurAModifier) {
        com.entreprise.gesdette.util.FenetreModaleUtil.ouvrirFormulaireFournisseur(fournisseurAModifier);
        chargerListeFournisseurs();
    }

    private void confirmerEtSupprimerFournisseur(Fournisseur fournisseur) {
        Alert boiteConfirmation = new Alert(Alert.AlertType.CONFIRMATION);
        boiteConfirmation.setTitle("Supprimer le fournisseur");
        boiteConfirmation.setHeaderText("Supprimer " + fournisseur.getNomComplet() + " ?");
        boiteConfirmation.setContentText("Cette action supprimera aussi tout son historique d'opérations. Cette action est irréversible.");

        com.entreprise.gesdette.util.FenetreModaleUtil.afficherAlerte(boiteConfirmation).ifPresent(reponse -> {
            if (reponse == ButtonType.OK) {
                try {
                    fournisseurDao.supprimer(fournisseur.getIdFournisseur());
                    chargerListeFournisseurs();
                } catch (SQLException erreurBaseDeDonnees) {
                    erreurBaseDeDonnees.printStackTrace();
                }
            }
        });
    }
}
