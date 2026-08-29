package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.util.FenetreModaleUtil;

import com.entreprise.gesdette.dao.ClientDao;
import com.entreprise.gesdette.model.Client;
import com.entreprise.gesdette.util.FormatteurMontant;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;

import java.sql.SQLException;
import java.util.List;

public class ListeClientsController {

    @FXML private Label libelleSousTitreListe;
    @FXML private TextField champRecherche;
    @FXML private TableView<Client> tableauClients;
    @FXML private TableColumn<Client, String> colonneNom;
    @FXML private TableColumn<Client, String> colonneDerniereOperation;
    @FXML private TableColumn<Client, String> colonneDetteTotale;
    @FXML private TableColumn<Client, String> colonneVerse;
    @FXML private TableColumn<Client, String> colonneResteAPayer;
    @FXML private TableColumn<Client, String> colonneStatut;
    @FXML private TableColumn<Client, Void> colonneActions;
    @FXML private HBox barrePaginationClients;
    @FXML private Button boutonPagePrecedenteClients;
    @FXML private Button boutonPageSuivanteClients;
    @FXML private Label libellePaginationNumeroClients;

    private static final int TAILLE_PAGE = 10;

    private final ClientDao clientDao = new ClientDao();
    private final ObservableList<Client> listeClientsAffichee = FXCollections.observableArrayList();
    private List<Client> tousLesClientsCourants = new java.util.ArrayList<>();
    private int pageCourante = 0;

    @FXML
    private void initialize() {
        configurerColonnes();

        Label placeholder = new Label("Aucun client ne correspond à votre recherche.");
        placeholder.setStyle("-fx-text-fill: #939CB3; -fx-font-size: 13.5px; -fx-padding: 30;");
        tableauClients.setPlaceholder(placeholder);

        chargerListeClients();

        champRecherche.textProperty().addListener((observable, ancienneValeur, nouvelleValeur) -> rechercherClients(nouvelleValeur));
    }

    @FXML
    private void gererPagePrecedente() {
        if (pageCourante > 0) {
            afficherPage(pageCourante - 1);
        }
    }

    @FXML
    private void gererPageSuivante() {
        int totalPages = Math.max(1, (int) Math.ceil((double) tousLesClientsCourants.size() / TAILLE_PAGE));
        if (pageCourante < totalPages - 1) {
            afficherPage(pageCourante + 1);
        }
    }

    /** Découpe la liste complète en pages de {@link #TAILLE_PAGE} et affiche la page demandée. */
    private void afficherPage(int pageDemandee) {
        int total = tousLesClientsCourants.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / TAILLE_PAGE));
        pageCourante = Math.max(0, Math.min(pageDemandee, totalPages - 1));

        int debut = pageCourante * TAILLE_PAGE;
        int fin = Math.min(debut + TAILLE_PAGE, total);
        listeClientsAffichee.setAll(fin > debut ? tousLesClientsCourants.subList(debut, fin) : java.util.List.of());

        // La barre de pagination n'apparaît que si plus de 10 clients.
        boolean paginationNecessaire = totalPages > 1;
        if (barrePaginationClients != null) {
            barrePaginationClients.setVisible(paginationNecessaire);
            barrePaginationClients.setManaged(paginationNecessaire);
        }
        if (boutonPagePrecedenteClients != null) boutonPagePrecedenteClients.setDisable(pageCourante == 0);
        if (boutonPageSuivanteClients != null) boutonPageSuivanteClients.setDisable(pageCourante >= totalPages - 1);
        if (libellePaginationNumeroClients != null) libellePaginationNumeroClients.setText("Page " + (pageCourante + 1) + " / " + totalPages);
    }

    /** À appeler après tout rechargement de {@link #tousLesClientsCourants} : réaffiche depuis la page 1. */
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

        tableauClients.setItems(listeClientsAffichee);
    }

    private TableCell<Client, String> creerCelluleBadgeStatut() {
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

    private TableCell<Client, Void> creerCelluleActions() {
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
                    Client client = getTableView().getItems().get(getIndex());
                    MainLayoutController.getInstance().afficherDetailClient(client.getIdClient());
                });
                boutonModifier.setOnAction(evenement -> {
                    Client client = getTableView().getItems().get(getIndex());
                    ouvrirFormulaireClient(client);
                });
                boutonSupprimer.setOnAction(evenement -> {
                    Client client = getTableView().getItems().get(getIndex());
                    confirmerEtSupprimerClient(client);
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

    private void chargerListeClients() {
        try {
            List<Client> clients = clientDao.listerTousAvecTotaux();
            tousLesClientsCourants = clients;
            mettreAJourSousTitre(clients);
            rafraichirPagination();
        } catch (SQLException erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
        }
    }

    private void rechercherClients(String motCleRecherche) {
        try {
            List<Client> clients = motCleRecherche == null || motCleRecherche.isBlank()
                    ? clientDao.listerTousAvecTotaux()
                    : clientDao.rechercherParNom(motCleRecherche);
            tousLesClientsCourants = clients;
            rafraichirPagination();
        } catch (SQLException erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
        }
    }

    private void mettreAJourSousTitre(List<Client> clients) {
        long nombreEnCours = clients.stream().filter(client -> !client.estSolde()).count();
        libelleSousTitreListe.setText(clients.size() + " clients enregistrés · " + nombreEnCours + " en cours");
    }

    @FXML
    private void gererClicAjouterClient() {
        ouvrirFormulaireClient(null);
    }

    @FXML
    private void gererClicAjouterOperation() {
        FenetreModaleUtil.ouvrirFormulaireOperation(true, -1);
        chargerListeClients();
    }

    private void ouvrirFormulaireClient(Client clientAModifier) {
        FenetreModaleUtil.ouvrirFormulaireClient(clientAModifier);
        chargerListeClients();
    }

    private void confirmerEtSupprimerClient(Client client) {
        Alert boiteConfirmation = new Alert(Alert.AlertType.CONFIRMATION);
        boiteConfirmation.setTitle("Supprimer le client");
        boiteConfirmation.setHeaderText("Supprimer " + client.getNomComplet() + " ?");
        boiteConfirmation.setContentText("Cette action supprimera aussi tout son historique d'opérations. Cette action est irréversible.");

        FenetreModaleUtil.afficherAlerte(boiteConfirmation).ifPresent(reponse -> {
            if (reponse == ButtonType.OK) {
                try {
                    clientDao.supprimer(client.getIdClient());
                    chargerListeClients();
                } catch (SQLException erreurBaseDeDonnees) {
                    erreurBaseDeDonnees.printStackTrace();
                }
            }
        });
    }
}
