package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.dao.ClientDao;
import com.entreprise.gesdette.dao.FournisseurDao;
import com.entreprise.gesdette.model.Client;
import com.entreprise.gesdette.model.Fournisseur;
import com.entreprise.gesdette.util.FenetreModaleUtil;
import com.entreprise.gesdette.util.FormatteurMontant;
import com.entreprise.gesdette.util.GenerateurRapportPdf;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.sql.SQLException;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Écran "Rapports" : liste consolidée des clients et fournisseurs
 * avec leur situation financière, exportable en PDF ou imprimable.
 */
public class RapportsController {

    @FXML private TabPane tabPane;
    @FXML private ComboBox<String> filtreStatut;

    private static final String STATUT_TOUS = "Tous les statuts";

    @FXML private TableView<Client> tableauRapportClients;
    @FXML private TableColumn<Client, String> colonneNomClient;
    @FXML private TableColumn<Client, String> colonneDerniereOperationClient;
    @FXML private TableColumn<Client, String> colonneDetteClient;
    @FXML private TableColumn<Client, String> colonneVerseClient;
    @FXML private TableColumn<Client, String> colonneResteClient;
    @FXML private TableColumn<Client, String> colonneStatutClient;

    @FXML private TableView<Fournisseur> tableauRapportFournisseurs;
    @FXML private TableColumn<Fournisseur, String> colonneNomFournisseur;
    @FXML private TableColumn<Fournisseur, String> colonneDerniereOperationFournisseur;
    @FXML private TableColumn<Fournisseur, String> colonneDetteFournisseur;
    @FXML private TableColumn<Fournisseur, String> colonneVerseFournisseur;
    @FXML private TableColumn<Fournisseur, String> colonneResteFournisseur;
    @FXML private TableColumn<Fournisseur, String> colonneStatutFournisseur;

    private final ClientDao clientDao = new ClientDao();
    private final FournisseurDao fournisseurDao = new FournisseurDao();

    private final ObservableList<Client> listeClients = FXCollections.observableArrayList();
    private final ObservableList<Fournisseur> listeFournisseurs = FXCollections.observableArrayList();
    private final FilteredList<Client> clientsFiltres = new FilteredList<>(listeClients);
    private final FilteredList<Fournisseur> fournisseursFiltres = new FilteredList<>(listeFournisseurs);

    @FXML
    private void initialize() {
        configurerFiltreStatut();
        configurerColonnesClients();
        configurerColonnesFournisseurs();
        chargerDonnees();
    }

    private void configurerFiltreStatut() {
        if (filtreStatut == null) return;
        filtreStatut.setItems(FXCollections.observableArrayList(STATUT_TOUS, "En cours", "Soldé"));
        filtreStatut.getSelectionModel().select(STATUT_TOUS);
        filtreStatut.getSelectionModel().selectedItemProperty().addListener((observable, ancien, nouveau) -> {
            clientsFiltres.setPredicate(creerPredicatStatut(nouveau, Client::getStatut));
            fournisseursFiltres.setPredicate(creerPredicatStatut(nouveau, Fournisseur::getStatut));
        });
    }

    private <T> Predicate<T> creerPredicatStatut(String statutSelectionne, Function<T, String> extracteurStatut) {
        if (statutSelectionne == null || STATUT_TOUS.equals(statutSelectionne)) {
            return element -> true;
        }
        return element -> statutSelectionne.equals(extracteurStatut.apply(element));
    }

    private void configurerColonnesClients() {
        colonneNomClient.setCellValueFactory(new PropertyValueFactory<>("nomComplet"));
        colonneDerniereOperationClient.setCellValueFactory(donnees ->
                new SimpleStringProperty(FormatteurMontant.formaterDate(donnees.getValue().getDateDerniereOperation())));
        colonneDetteClient.setCellValueFactory(donnees ->
                new SimpleStringProperty(FormatteurMontant.formaterMontant(donnees.getValue().getMontantTotalDette())));
        colonneVerseClient.setCellValueFactory(donnees ->
                new SimpleStringProperty(FormatteurMontant.formaterMontant(donnees.getValue().getMontantTotalVerse())));
        colonneResteClient.setCellValueFactory(donnees ->
                new SimpleStringProperty(FormatteurMontant.formaterMontant(donnees.getValue().getResteAPayer())));
        colonneStatutClient.setCellValueFactory(donnees ->
                new SimpleStringProperty(donnees.getValue().getStatut()));
        tableauRapportClients.setItems(clientsFiltres);
    }

    private void configurerColonnesFournisseurs() {
        colonneNomFournisseur.setCellValueFactory(new PropertyValueFactory<>("nomComplet"));
        colonneDerniereOperationFournisseur.setCellValueFactory(donnees ->
                new SimpleStringProperty(FormatteurMontant.formaterDate(donnees.getValue().getDateDerniereOperation())));
        colonneDetteFournisseur.setCellValueFactory(donnees ->
                new SimpleStringProperty(FormatteurMontant.formaterMontant(donnees.getValue().getMontantTotalDette())));
        colonneVerseFournisseur.setCellValueFactory(donnees ->
                new SimpleStringProperty(FormatteurMontant.formaterMontant(donnees.getValue().getMontantTotalVerse())));
        colonneResteFournisseur.setCellValueFactory(donnees ->
                new SimpleStringProperty(FormatteurMontant.formaterMontant(donnees.getValue().getResteAPayer())));
        colonneStatutFournisseur.setCellValueFactory(donnees ->
                new SimpleStringProperty(donnees.getValue().getStatut()));
        tableauRapportFournisseurs.setItems(fournisseursFiltres);
    }

    private void chargerDonnees() {
        try {
            listeClients.setAll(clientDao.listerTousAvecTotaux());
        } catch (SQLException erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
        }
        try {
            listeFournisseurs.setAll(fournisseurDao.listerTousAvecTotaux());
        } catch (SQLException erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
        }
    }

    private boolean ongletClientsSelectionne() {
        return tabPane.getSelectionModel().getSelectedIndex() == 0;
    }

    @FXML
    private void gererClicExporterPdf() {
        try {
            boolean rapportClients = ongletClientsSelectionne();
            ObservableList<?> listeAExporter = rapportClients ? clientsFiltres : fournisseursFiltres;
            if (listeAExporter.isEmpty()) {
                afficherAlerte(Alert.AlertType.WARNING, "Rien à exporter",
                        "Aucune donnée à exporter pour ce rapport.");
                return;
            }

            FileChooser selecteurFichier = new FileChooser();
            selecteurFichier.setTitle("Exporter le rapport en PDF");
            selecteurFichier.setInitialDirectory(repertoireInitialValide());
            selecteurFichier.setInitialFileName(rapportClients ? "rapport_clients.pdf" : "rapport_fournisseurs.pdf");
            selecteurFichier.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichier PDF", "*.pdf"));

            Stage fenetre = (Stage) tabPane.getScene().getWindow();
            File fichierDestination = selecteurFichier.showSaveDialog(fenetre);
            if (fichierDestination == null) {
                return;
            }
            if (!fichierDestination.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
                fichierDestination = new File(fichierDestination.getParentFile(), fichierDestination.getName() + ".pdf");
            }

            if (rapportClients) {
                GenerateurRapportPdf.genererRapportClients(clientsFiltres, fichierDestination);
            } else {
                GenerateurRapportPdf.genererRapportFournisseurs(fournisseursFiltres, fichierDestination);
            }
            afficherAlerte(Alert.AlertType.INFORMATION, "Export réussi",
                    "Le rapport a été enregistré dans :\n" + fichierDestination.getAbsolutePath());
        } catch (Throwable erreurExport) {
            // Throwable (et pas seulement Exception) : une dépendance manquante au
            // runtime (ex. OpenPDF pas encore récupéré par Maven) lève une Error
            // (NoClassDefFoundError) qu'un simple catch (Exception) laisserait
            // passer silencieusement, donnant l'impression que "rien ne se passe".
            erreurExport.printStackTrace();
            afficherAlerte(Alert.AlertType.ERROR, "Échec de l'export",
                    "Impossible de générer le PDF : " + erreurExport);
        }
    }

    private File repertoireInitialValide() {
        File dossierDocuments = new File(System.getProperty("user.home"), "Documents");
        if (dossierDocuments.isDirectory()) {
            return dossierDocuments;
        }
        File dossierPersonnel = new File(System.getProperty("user.home"));
        return dossierPersonnel.isDirectory() ? dossierPersonnel : null;
    }

    @FXML
    private void gererClicImprimer() {
        Node tableauAImprimer = ongletClientsSelectionne() ? tableauRapportClients : tableauRapportFournisseurs;

        PrinterJob tacheImpression = PrinterJob.createPrinterJob();
        if (tacheImpression == null) {
            afficherAlerte(Alert.AlertType.ERROR, "Impression indisponible",
                    "Aucune imprimante n'a été détectée sur ce poste.");
            return;
        }

        Stage fenetre = (Stage) tabPane.getScene().getWindow();
        if (!tacheImpression.showPrintDialog(fenetre)) {
            return;
        }

        if (tacheImpression.printPage(tableauAImprimer)) {
            tacheImpression.endJob();
        }
    }

    private void afficherAlerte(Alert.AlertType type, String titre, String message) {
        Alert alerte = new Alert(type);
        alerte.setTitle(titre);
        alerte.setHeaderText(null);
        alerte.setContentText(message);
        FenetreModaleUtil.afficherAlerte(alerte);
    }
}
