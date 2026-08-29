package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.dao.ClientDao;
import com.entreprise.gesdette.dao.OperationClientDao;
import com.entreprise.gesdette.model.Client;
import com.entreprise.gesdette.model.LigneProduit;
import com.entreprise.gesdette.model.OperationClient;
import com.entreprise.gesdette.util.FenetreModaleUtil;
import com.entreprise.gesdette.util.FormatteurMontant;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.math.BigDecimal;

public class DetailClientController {

    @FXML private Label libelleInitialesClient;
    @FXML private Label libelleNomClient;
    @FXML private Label libelleTelephoneClient;
    @FXML private Label libelleAdresseClient;
    @FXML private Label libelleStatutClient;
    @FXML private Label libelleMontantTotalDette;
    @FXML private Label libelleMontantTotalVerse;
    @FXML private Label libelleResteAPayer;
    @FXML private VBox conteneurPaiements;
    @FXML private VBox conteneurProduits;
    @FXML private TabPane tabPane;
    @FXML private Tab ongletDetail;
    @FXML private javafx.scene.control.Button boutonAjouterOperation;

    private final ClientDao clientDao = new ClientDao();
    private final OperationClientDao operationClientDao = new OperationClientDao();
    private int idClientCourant;
    private Client clientCourant;

    @FXML
    private void initialize() {
        chargerFicheClient();
    }

    public void initialiserAvecClient(int idClient) {
        this.idClientCourant = idClient;
        chargerFicheClient();
    }

    private void chargerFicheClient() {
        try {
            if (idClientCourant <= 0) {
                List<Client> liste = clientDao.listerTousAvecTotaux();
                if (liste != null && !liste.isEmpty()) {
                    clientCourant = liste.get(0);
                    idClientCourant = clientCourant.getIdClient();
                }
            } else {
                clientCourant = clientDao.trouverParId(idClientCourant);
            }

            if (clientCourant == null) {
                List<Client> tous = clientDao.listerTousAvecTotaux();
                if (tous != null && !tous.isEmpty()) {
                    clientCourant = tous.get(0);
                    idClientCourant = clientCourant.getIdClient();
                } else {
                    clientCourant = new Client();
                    clientCourant.setIdClient(1);
                    clientCourant.setNomComplet("Client");
                    clientCourant.setTelephone("Non renseigné");
                    clientCourant.setAdresse("Non renseignée");
                    clientCourant.setMontantTotalDette(BigDecimal.ZERO);
                    clientCourant.setMontantTotalVerse(BigDecimal.ZERO);
                }
            }

            libelleInitialesClient.setText(calculerInitiales(clientCourant.getNomComplet()));
            libelleNomClient.setText(clientCourant.getNomComplet());
            libelleTelephoneClient.setText(clientCourant.getTelephone() == null || clientCourant.getTelephone().isEmpty()
                    ? "Téléphone non renseigné" : clientCourant.getTelephone());
            libelleAdresseClient.setText(clientCourant.getAdresse() == null || clientCourant.getAdresse().isEmpty()
                    ? "Adresse non renseignée" : clientCourant.getAdresse());

            String statut = clientCourant.getStatut();
            if (statut == null || statut.isEmpty()) statut = "Soldé";
            libelleStatutClient.setText(statut);
            libelleStatutClient.getStyleClass().removeAll("badgeSolde", "badgeEnCours", "badgeNeutre");
            if ("Soldé".equalsIgnoreCase(statut)) {
                libelleStatutClient.getStyleClass().add("badgeSolde");
            } else if ("En cours".equalsIgnoreCase(statut)) {
                libelleStatutClient.getStyleClass().add("badgeEnCours");
            } else {
                libelleStatutClient.getStyleClass().add("badgeNeutre");
            }

            BigDecimal totalDette = clientCourant.getMontantTotalDette() != null ? clientCourant.getMontantTotalDette() : BigDecimal.ZERO;
            BigDecimal totalVerse = clientCourant.getMontantTotalVerse() != null ? clientCourant.getMontantTotalVerse() : BigDecimal.ZERO;
            BigDecimal reste = clientCourant.getResteAPayer() != null ? clientCourant.getResteAPayer() : BigDecimal.ZERO;

            libelleMontantTotalDette.setText(FormatteurMontant.formaterMontantAvecDevise(totalDette));
            libelleMontantTotalVerse.setText(FormatteurMontant.formaterMontantAvecDevise(totalVerse));
            libelleResteAPayer.setText(FormatteurMontant.formaterMontantAvecDevise(reste));

            if (boutonAjouterOperation != null) {
                boutonAjouterOperation.setDisable(false);
            }

            if (tabPane != null) {
                tabPane.getTabs().forEach(tab -> tab.setClosable(false));
            }

            try {
                chargerHistorique();
            } catch (Exception eHistory) {
                eHistory.printStackTrace();
            }
        } catch (Exception erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
        }
    }

    private BigDecimal[] calculerMontantsCycleActuel(List<OperationClient> historiqueComplet) {
        BigDecimal montantDette = BigDecimal.ZERO;
        BigDecimal montantVerse = BigDecimal.ZERO;

        if (clientCourant != null && "Soldé".equals(clientCourant.getStatut())) {
            return new BigDecimal[] { BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO };
        }

        if (historiqueComplet == null || historiqueComplet.isEmpty()) {
            return new BigDecimal[] { BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO };
        }

        List<OperationClient> historiqueChronologique = new java.util.ArrayList<>(historiqueComplet);
        java.util.Collections.reverse(historiqueChronologique);

        LocalDateTime dateDernierSoldeZero = null;
        BigDecimal soldeCourant = BigDecimal.ZERO;
        for (OperationClient operation : historiqueChronologique) {
            if (operation == null || operation.getDateOperation() == null) {
                continue;
            }

            BigDecimal montantOperation = operation.estOperationProduit()
                    ? operation.getMontantProduits()
                    : (operation.getMontantPaye() == null ? BigDecimal.ZERO : operation.getMontantPaye());

            if (operation.estOperationProduit()) {
                soldeCourant = soldeCourant.add(montantOperation);
            } else {
                soldeCourant = soldeCourant.subtract(montantOperation);
            }

            if (soldeCourant.compareTo(BigDecimal.ZERO) == 0) {
                dateDernierSoldeZero = operation.getDateOperation();
            }
        }

        for (OperationClient operation : historiqueChronologique) {
            if (operation == null || operation.getDateOperation() == null) {
                continue;
            }

            if (dateDernierSoldeZero != null && !operation.getDateOperation().isAfter(dateDernierSoldeZero)) {
                continue;
            }

            if (operation.estOperationProduit()) {
                montantDette = montantDette.add(operation.getMontantProduits());
            } else {
                montantVerse = montantVerse.add(operation.getMontantPaye() == null ? BigDecimal.ZERO : operation.getMontantPaye());
            }
        }

        if (dateDernierSoldeZero == null) {
            montantDette = BigDecimal.ZERO;
            montantVerse = BigDecimal.ZERO;
            for (OperationClient operation : historiqueChronologique) {
                if (operation.estOperationProduit()) {
                    montantDette = montantDette.add(operation.getMontantProduits());
                } else {
                    montantVerse = montantVerse.add(operation.getMontantPaye() == null ? BigDecimal.ZERO : operation.getMontantPaye());
                }
            }
        }

        BigDecimal reste = montantDette.subtract(montantVerse);
        return new BigDecimal[] { montantDette, montantVerse, reste };
    }

    private void chargerHistorique() throws SQLException {
        List<OperationClient> historiqueComplet = operationClientDao.listerHistoriqueParClient(idClientCourant);
        List<OperationClient> historiqueChrono = new java.util.ArrayList<>();
        if (historiqueComplet != null) {
            historiqueChrono.addAll(historiqueComplet);
            java.util.Collections.reverse(historiqueChrono);
        }

        conteneurPaiements.getChildren().clear();
        conteneurProduits.getChildren().clear();

        GridPane enTeteCommun = new GridPane();
        ajouterColonnesSousTableau(enTeteCommun);
        enTeteCommun.setHgap(10);
        Label hProduit = new Label("Nom article"); hProduit.getStyleClass().add("enTeteSousTableau");
        Label hPrix = new Label("Prix unitaire"); hPrix.getStyleClass().add("enTeteSousTableau");
        Label hQte = new Label("Qté"); hQte.getStyleClass().add("enTeteSousTableau");
        Label hMontant = new Label("Montant"); hMontant.getStyleClass().add("enTeteSousTableau");
        enTeteCommun.addRow(0, hProduit, hPrix, hQte, hMontant);
        conteneurProduits.getChildren().add(enTeteCommun);

        List<DebtCycle> dettesEnCours = new java.util.ArrayList<>();
        List<DebtCycle> dettesSoldees = new java.util.ArrayList<>();
        DebtCycle cycleActuel = null;
        BigDecimal soldeCycle = BigDecimal.ZERO;

        for (OperationClient operation : historiqueChrono) {
            if (operation == null) {
                continue;
            }

            if (operation.estOperationProduit()) {
                if (cycleActuel == null) {
                    cycleActuel = new DebtCycle();
                    cycleActuel.dateDebut = operation.getDateOperation();
                }
                cycleActuel.montantDette = cycleActuel.montantDette.add(operation.getMontantProduits());
                cycleActuel.operations.add(operation);
                soldeCycle = soldeCycle.add(operation.getMontantProduits());
                continue;
            }

            if (cycleActuel == null) {
                continue;
            }

            BigDecimal montantPaye = operation.getMontantPaye() == null ? BigDecimal.ZERO : operation.getMontantPaye();
            cycleActuel.montantAvance = cycleActuel.montantAvance.add(montantPaye);
            cycleActuel.paiements.add(operation);
            soldeCycle = soldeCycle.subtract(montantPaye);

            if (soldeCycle.compareTo(BigDecimal.ZERO) == 0) {
                cycleActuel.reste = BigDecimal.ZERO;
                dettesSoldees.add(cycleActuel);
                cycleActuel = null;
                soldeCycle = BigDecimal.ZERO;
            }
        }

        if (cycleActuel != null && cycleActuel.montantDette.compareTo(BigDecimal.ZERO) > 0) {
            cycleActuel.reste = cycleActuel.montantDette.subtract(cycleActuel.montantAvance);
            dettesEnCours.add(cycleActuel);
        }

        if (!dettesEnCours.isEmpty()) {
            conteneurPaiements.getChildren().add(construireBlocDettesEnCours(dettesEnCours));
        }

        if (!dettesSoldees.isEmpty()) {
            conteneurPaiements.getChildren().add(construireBlocDettesSoldees(dettesSoldees));
        }

        if (conteneurPaiements.getChildren().isEmpty()) {
            Label vide = new Label("Aucune dette enregistrée.");
            vide.getStyleClass().add("texteMuted");
            vide.setPadding(new Insets(12, 12, 12, 12));
            conteneurPaiements.getChildren().add(vide);
        }

        boolean aDesProduits = false;
        for (OperationClient operation : historiqueComplet) {
            if (operation != null && operation.estOperationProduit() && operation.getLignesProduits() != null && !operation.getLignesProduits().isEmpty()) {
                aDesProduits = true;
                conteneurProduits.getChildren().add(construireCarteOperationProduit(operation));
            }
        }

        if (!aDesProduits) {
            Label messageVide = new Label("Aucun produit vendu enregistré pour ce client.");
            messageVide.getStyleClass().add("texteMuted");
            messageVide.setPadding(new Insets(16, 16, 16, 16));
            conteneurProduits.getChildren().add(messageVide);
        }
    }

    private VBox construireCarteOperationProduit(OperationClient operation) {
        VBox carte = new VBox(0);
        carte.getStyleClass().add("carteProduitsVendus");

        HBox enteteDate = new HBox(10);
        enteteDate.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        enteteDate.getStyleClass().add("enteteCarteProduit");
        enteteDate.setPadding(new Insets(10, 14, 10, 14));

        String dateStr = FormatteurMontant.formaterDateHeure(operation.getDateOperation());
        Label lblDate = new Label("Opération du " + dateStr);
        lblDate.getStyleClass().add("titreCarteProduit");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        int nbArticles = operation.getLignesProduits().size();
        Label lblNombreArticles = new Label(nbArticles + (nbArticles > 1 ? " articles" : " article"));
        lblNombreArticles.getStyleClass().add("badgeArticlesProduit");

        enteteDate.getChildren().addAll(lblDate, spacer, lblNombreArticles);
        carte.getChildren().add(enteteDate);

        GridPane grille = new GridPane();
        grille.getStyleClass().add("grilleProduitsVendus");
        grille.setHgap(10);
        grille.setVgap(6);
        grille.setPadding(new Insets(10, 14, 10, 14));

        ColumnConstraints colNom = new ColumnConstraints(); colNom.setPercentWidth(44);
        ColumnConstraints colPrix = new ColumnConstraints(); colPrix.setPercentWidth(20);
        ColumnConstraints colQte = new ColumnConstraints(); colQte.setPercentWidth(14);
        ColumnConstraints colMontant = new ColumnConstraints(); colMontant.setPercentWidth(22);
        grille.getColumnConstraints().addAll(colNom, colPrix, colQte, colMontant);

        Label hNom = new Label("NOM ARTICLE"); hNom.getStyleClass().add("enTeteColonneProduits");
        Label hPrix = new Label("PRIX UNITAIRE"); hPrix.getStyleClass().add("enTeteColonneProduitsNum");
        Label hQte = new Label("QTÉ"); hQte.getStyleClass().add("enTeteColonneProduitsNum");
        Label hMontant = new Label("MONTANT TOTAL"); hMontant.getStyleClass().add("enTeteColonneProduitsNum");

        grille.addRow(0, hNom, hPrix, hQte, hMontant);

        int row = 1;
        for (LigneProduit lp : operation.getLignesProduits()) {
            Label nomP = new Label(lp.getNomProduit()); nomP.getStyleClass().add("celluleNomProduit");
            Label prixP = new Label(FormatteurMontant.formaterMontantAvecDevise(lp.getPrixUnitaire())); prixP.getStyleClass().add("celluleNumProduit");
            Label qteP = new Label(String.valueOf(lp.getQuantite())); qteP.getStyleClass().add("celluleNumProduit");
            Label montantP = new Label(FormatteurMontant.formaterMontantAvecDevise(lp.getMontantLigne())); montantP.getStyleClass().add("celluleMontantProduit");

            grille.addRow(row, nomP, prixP, qteP, montantP);
            row++;
        }

        carte.getChildren().add(grille);

        HBox ligneTotal = new HBox(12);
        ligneTotal.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        ligneTotal.getStyleClass().add("piedCarteProduit");
        ligneTotal.setPadding(new Insets(10, 14, 10, 14));

        Label lblTotalLibelle = new Label("Total opération :");
        lblTotalLibelle.getStyleClass().add("libelleTotalProduit");
        Label lblTotalValeur = new Label(FormatteurMontant.formaterMontantAvecDevise(operation.getMontantProduits()));
        lblTotalValeur.getStyleClass().add("valeurTotalProduit");

        ligneTotal.getChildren().addAll(lblTotalLibelle, lblTotalValeur);
        carte.getChildren().add(ligneTotal);

        return carte;
    }

    private void appliquerContraintesColonnesDette(GridPane grille) {
        grille.getColumnConstraints().clear();
        ColumnConstraints c0 = new ColumnConstraints(); c0.setPercentWidth(12); // Date
        ColumnConstraints c1 = new ColumnConstraints(); c1.setPercentWidth(9);  // Heure
        ColumnConstraints c2 = new ColumnConstraints(); c2.setPercentWidth(18); // Type
        ColumnConstraints c3 = new ColumnConstraints(); c3.setPercentWidth(19); // Montant Dette
        ColumnConstraints c4 = new ColumnConstraints(); c4.setPercentWidth(19); // Montant Avancé
        ColumnConstraints c5 = new ColumnConstraints(); c5.setPercentWidth(14); // Reste à Payer
        ColumnConstraints c6 = new ColumnConstraints(); c6.setPercentWidth(9);  // Statut
        grille.getColumnConstraints().addAll(c0, c1, c2, c3, c4, c5, c6);
    }

    private VBox construireBlocDettesEnCours(List<DebtCycle> dettesEnCours) {
        VBox bloc = new VBox(0);
        bloc.setPadding(new Insets(0, 0, 20, 0));

        Label titre = new Label("Nouvelles Dettes (En cours)");
        titre.getStyleClass().add("titreSectionSimple");
        titre.setPadding(new Insets(0, 0, 10, 0));
        bloc.getChildren().add(titre);

        GridPane entete = new GridPane();
        entete.getStyleClass().add("tableauDetteHeader");
        entete.setHgap(8);
        appliquerContraintesColonnesDette(entete);

        Label hDate = new Label("DATE"); hDate.getStyleClass().add("tableauDetteHeaderLabel");
        Label hHeure = new Label("HEURE"); hHeure.getStyleClass().add("tableauDetteHeaderLabel");
        Label hType = new Label("TYPE"); hType.getStyleClass().add("tableauDetteHeaderLabel");
        Label hDette = new Label("MONTANT DETTE"); hDette.getStyleClass().add("tableauDetteHeaderLabel");
        Label hAvance = new Label("MONTANT AVANCÉ"); hAvance.getStyleClass().add("tableauDetteHeaderLabel");
        Label hReste = new Label("RESTE À PAYER"); hReste.getStyleClass().add("tableauDetteHeaderLabel");
        Label hStatut = new Label("STATUT"); hStatut.getStyleClass().add("tableauDetteHeaderLabel");

        entete.addRow(0, hDate, hHeure, hType, hDette, hAvance, hReste, hStatut);
        bloc.getChildren().add(entete);

        for (int i = 0; i < dettesEnCours.size(); i++) {
            DebtCycle cycle = dettesEnCours.get(i);
            boolean estDerniereLigne = (i == dettesEnCours.size() - 1);
            GridPane ligne = construireLigneCycle(cycle, true, estDerniereLigne);
            bloc.getChildren().add(ligne);
        }
        return bloc;
    }

    private VBox construireBlocDettesSoldees(List<DebtCycle> dettesSoldees) {
        VBox bloc = new VBox(0);
        bloc.setPadding(new Insets(10, 0, 10, 0));

        HBox enteteTitre = new HBox(10);
        enteteTitre.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        enteteTitre.setPadding(new Insets(0, 0, 10, 0));

        Label titre = new Label("Dettes Soldées (Historique)");
        titre.getStyleClass().add("titreSectionSimple");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label indication = new Label("Cliquez sur une opération pour voir le détail");
        indication.getStyleClass().add("texteIndication");

        enteteTitre.getChildren().addAll(titre, spacer, indication);
        bloc.getChildren().add(enteteTitre);

        GridPane entete = new GridPane();
        entete.getStyleClass().add("tableauDetteHeader");
        entete.setHgap(8);
        appliquerContraintesColonnesDette(entete);

        Label hDate = new Label("DATE"); hDate.getStyleClass().add("tableauDetteHeaderLabel");
        Label hHeure = new Label("HEURE"); hHeure.getStyleClass().add("tableauDetteHeaderLabel");
        Label hType = new Label("TYPE"); hType.getStyleClass().add("tableauDetteHeaderLabel");
        Label hDette = new Label("MONTANT DETTE"); hDette.getStyleClass().add("tableauDetteHeaderLabel");
        Label hAvance = new Label("MONTANT AVANCÉ"); hAvance.getStyleClass().add("tableauDetteHeaderLabel");
        Label hReste = new Label("RESTE À PAYER"); hReste.getStyleClass().add("tableauDetteHeaderLabel");
        Label hStatut = new Label("STATUT"); hStatut.getStyleClass().add("tableauDetteHeaderLabel");

        entete.addRow(0, hDate, hHeure, hType, hDette, hAvance, hReste, hStatut);
        bloc.getChildren().add(entete);

        for (int i = 0; i < dettesSoldees.size(); i++) {
            DebtCycle cycle = dettesSoldees.get(i);
            boolean estDerniereLigne = (i == dettesSoldees.size() - 1);

            VBox ligneAccordion = new VBox(0);
            GridPane ligne = construireLigneCycle(cycle, false, estDerniereLigne);
            ligneAccordion.getChildren().add(ligne);

            if (!cycle.paiements.isEmpty()) {
                GridPane sousTableau = construireSousTableauPaiements(cycle);
                sousTableau.setVisible(false);
                sousTableau.setManaged(false);

                Label chevron = new Label("›");
                chevron.getStyleClass().add("chevronDette");

                Label lblStatut = new Label("Soldée");
                lblStatut.getStyleClass().add("badgeSolde");
                HBox boxStatut = new HBox(6, lblStatut, chevron);
                boxStatut.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

                ligne.getChildren().removeIf(node -> GridPane.getColumnIndex(node) != null && GridPane.getColumnIndex(node) == 6);
                ligne.add(boxStatut, 6, 0);

                ligne.getStyleClass().add("ligneDetteCliquable");
                Tooltip.install(ligne, new Tooltip("Cliquez pour voir le détail des acomptes"));

                ligne.setOnMouseClicked(event -> {
                    boolean visible = !sousTableau.isVisible();
                    sousTableau.setVisible(visible);
                    sousTableau.setManaged(visible);
                    chevron.setRotate(visible ? 90 : 0);
                });
                ligneAccordion.getChildren().add(sousTableau);
            }

            bloc.getChildren().add(ligneAccordion);
        }
        return bloc;
    }

    private GridPane construireLigneCycle(DebtCycle cycle, boolean enCours, boolean estDerniereLigne) {
        GridPane ligne = new GridPane();
        ligne.getStyleClass().add("ligneDette");
        if (estDerniereLigne) {
            ligne.getStyleClass().add("derniereLigneDette");
        }
        ligne.setHgap(8);
        appliquerContraintesColonnesDette(ligne);

        String date = cycle.dateDebut == null ? "—" : cycle.dateDebut.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String heure = cycle.dateDebut == null ? "—" : cycle.dateDebut.toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
        String type = "Paiement";

        Label lblDate = new Label(date);
        Label lblHeure = new Label(heure);
        Label lblType = new Label(type);
        lblType.getStyleClass().add("badgeTypeDette");

        Label lblMontantDette = new Label(FormatteurMontant.formaterMontantAvecDevise(cycle.montantDette));
        Label lblMontantAvance = new Label(FormatteurMontant.formaterMontantAvecDevise(cycle.montantAvance));
        Label lblReste = new Label(FormatteurMontant.formaterMontantAvecDevise(cycle.reste));

        Label lblStatut = new Label(enCours ? "En cours" : "Soldée");
        lblStatut.getStyleClass().add(enCours ? "badgeEnCours" : "badgeSolde");

        lblDate.getStyleClass().add("tableauDetteCell");
        lblHeure.getStyleClass().add("tableauDetteCell");
        lblMontantDette.getStyleClass().add("tableauDetteMontant");
        lblMontantAvance.getStyleClass().add("tableauDetteMontant");
        lblReste.getStyleClass().add("tableauDetteMontantWarn");

        ligne.add(lblDate, 0, 0);
        ligne.add(lblHeure, 1, 0);
        ligne.add(lblType, 2, 0);
        ligne.add(lblMontantDette, 3, 0);
        ligne.add(lblMontantAvance, 4, 0);
        ligne.add(lblReste, 5, 0);
        ligne.add(lblStatut, 6, 0);
        return ligne;
    }

    private GridPane construireSousTableauPaiements(DebtCycle cycle) {
        GridPane tableau = new GridPane();
        tableau.getStyleClass().add("tableauPaiementDetail");
        tableau.setPadding(new Insets(10, 12, 12, 12));
        tableau.setHgap(8);
        tableau.setVgap(6);
        appliquerContraintesColonnesDette(tableau);

        Label hDate = new Label("DATE"); hDate.getStyleClass().add("tableauDetteHeaderLabel");
        Label hHeure = new Label("HEURE"); hHeure.getStyleClass().add("tableauDetteHeaderLabel");
        Label hType = new Label("TYPE"); hType.getStyleClass().add("tableauDetteHeaderLabel");
        Label hDette = new Label("MONTANT DETTE"); hDette.getStyleClass().add("tableauDetteHeaderLabel");
        Label hAvance = new Label("MONTANT AVANCÉ"); hAvance.getStyleClass().add("tableauDetteHeaderLabel");
        Label hRestant = new Label("RESTE À PAYER"); hRestant.getStyleClass().add("tableauDetteHeaderLabel");
        Label hMode = new Label("MODE"); hMode.getStyleClass().add("tableauDetteHeaderLabel");

        tableau.addRow(0, hDate, hHeure, hType, hDette, hAvance, hRestant, hMode);

        BigDecimal resteCalcul = cycle.montantDette;
        int rowIdx = 1;
        for (OperationClient paiement : cycle.paiements) {
            BigDecimal montantPaye = (paiement == null || paiement.getMontantPaye() == null) ? BigDecimal.ZERO : paiement.getMontantPaye();
            resteCalcul = resteCalcul.subtract(montantPaye);
            if (resteCalcul.compareTo(BigDecimal.ZERO) < 0) {
                resteCalcul = BigDecimal.ZERO;
            }

            String date = (paiement == null || paiement.getDateOperation() == null) ? "—" : paiement.getDateOperation().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            String heure = (paiement == null || paiement.getDateOperation() == null) ? "—" : paiement.getDateOperation().toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));

            Label dateP = new Label(date);
            Label heureP = new Label(heure);
            Label typeP = new Label("Paiement"); typeP.getStyleClass().add("typeDettePaiement");

            Label montantDetteP = new Label(FormatteurMontant.formaterMontantAvecDevise(cycle.montantDette));
            Label montantAvanceP = new Label(FormatteurMontant.formaterMontantAvecDevise(montantPaye));
            Label montantRestantP = new Label(FormatteurMontant.formaterMontantAvecDevise(resteCalcul));

            String modeStr = (paiement == null || paiement.getModePaiement() == null || paiement.getModePaiement().isEmpty()) ? "Espèces" : paiement.getModePaiement();
            Label modeP = new Label(modeStr);

            dateP.getStyleClass().add("tableauDetteCell");
            heureP.getStyleClass().add("tableauDetteCell");
            montantDetteP.getStyleClass().add("tableauDetteMontant");
            montantAvanceP.getStyleClass().add("tableauDetteMontant");
            montantRestantP.getStyleClass().add("tableauDetteMontantWarn");
            modeP.getStyleClass().add("tableauDetteCell");

            tableau.addRow(rowIdx, dateP, heureP, typeP, montantDetteP, montantAvanceP, montantRestantP, modeP);
            rowIdx++;
        }

        return tableau;
    }

    private static final class DebtCycle {
        private LocalDateTime dateDebut;
        private BigDecimal montantDette = BigDecimal.ZERO;
        private BigDecimal montantAvance = BigDecimal.ZERO;
        private BigDecimal reste = BigDecimal.ZERO;
        private final java.util.List<OperationClient> operations = new java.util.ArrayList<>();
        private final java.util.List<OperationClient> paiements = new java.util.ArrayList<>();
    }

    private GridPane construireLigneOperation(OperationClient operation) {
        return construireLignePaiement(operation, false);
    }

    private GridPane construireLignePaiement(OperationClient operation, boolean nouvelleDette) {
        return null;
    }

    

    private VBox construirePanneauDetailProduits(OperationClient operation) {
        VBox panneau = new VBox(2);
        panneau.getStyleClass().add("panneauDetailProduits");
        panneau.setPadding(new Insets(8, 20, 10, 46));

        GridPane enTete = new GridPane();
        enTete.setHgap(10);
        Label libelleProduit = new Label("Produit"); libelleProduit.getStyleClass().add("enTeteSousTableau");
        Label libellePrix = new Label("Prix unit."); libellePrix.getStyleClass().add("enTeteSousTableau");
        Label libelleQte = new Label("Qté"); libelleQte.getStyleClass().add("enTeteSousTableau");
        Label libelleMontant = new Label("Montant"); libelleMontant.getStyleClass().add("enTeteSousTableau");
        ajouterColonnesSousTableau(enTete);
        enTete.addRow(0, libelleProduit, libellePrix, libelleQte, libelleMontant);
        panneau.getChildren().add(enTete);

        for (LigneProduit ligne : operation.getLignesProduits()) {
            GridPane ligneGrille = new GridPane();
            ligneGrille.setHgap(10);
            ajouterColonnesSousTableau(ligneGrille);
            Label nom = new Label(ligne.getNomProduit());
            Label prix = new Label(FormatteurMontant.formaterMontant(ligne.getPrixUnitaire()));
            Label qte = new Label(String.valueOf(ligne.getQuantite()));
            Label montantLigne = new Label(FormatteurMontant.formaterMontant(ligne.getMontantLigne()));
            nom.getStyleClass().add("texteSousTableau");
            prix.getStyleClass().add("texteSousTableauNum");
            qte.getStyleClass().add("texteSousTableauNum");
            montantLigne.getStyleClass().add("texteSousTableauNum");
            ligneGrille.addRow(0, nom, prix, qte, montantLigne);
            panneau.getChildren().add(ligneGrille);
        }

        GridPane ligneTotal = new GridPane();
        ligneTotal.setHgap(10);
        ajouterColonnesSousTableau(ligneTotal);
        Label libelleLigneTotal = new Label("Total opération");
        libelleLigneTotal.getStyleClass().add("texteSousTableauTotal");
        Label valeurTotal = new Label(FormatteurMontant.formaterMontant(operation.getMontantProduits()));
        valeurTotal.getStyleClass().add("texteSousTableauTotal");
        ligneTotal.addRow(0, libelleLigneTotal, new Label(), new Label(), valeurTotal);
        panneau.getChildren().add(ligneTotal);

        return panneau;
    }

    private void ajouterColonnesSousTableau(GridPane grille) {
        ColumnConstraints colonne1 = new ColumnConstraints(); colonne1.setPercentWidth(46);
        ColumnConstraints colonne2 = new ColumnConstraints(); colonne2.setPercentWidth(20);
        ColumnConstraints colonne3 = new ColumnConstraints(); colonne3.setPercentWidth(14);
        ColumnConstraints colonne4 = new ColumnConstraints(); colonne4.setPercentWidth(20);
        grille.getColumnConstraints().addAll(colonne1, colonne2, colonne3, colonne4);
    }

    @FXML
    private void gererClicRetour() {
        MainLayoutController.getInstance().afficherListeClients();
    }

    @FXML
    private void gererClicModifier() {
        FenetreModaleUtil.ouvrirFormulaireClient(clientCourant);
        chargerFicheClient();
    }

    @FXML
    private void gererClicAjouterOperation() {
        FenetreModaleUtil.ouvrirFormulaireOperation(true, idClientCourant);
        chargerFicheClient();
    }

    private String calculerInitiales(String nomComplet) {
        String[] parties = nomComplet.trim().split("\\s+");
        StringBuilder initiales = new StringBuilder();
        for (String partie : parties) {
            if (!partie.isEmpty() && initiales.length() < 2) {
                initiales.append(Character.toUpperCase(partie.charAt(0)));
            }
        }
        return initiales.toString();
    }
}
