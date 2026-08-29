package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.dao.FournisseurDao;
import com.entreprise.gesdette.dao.OperationFournisseurDao;
import com.entreprise.gesdette.model.Fournisseur;
import com.entreprise.gesdette.model.LigneProduit;
import com.entreprise.gesdette.model.OperationFournisseur;
import com.entreprise.gesdette.util.FenetreModaleUtil;
import com.entreprise.gesdette.util.FormatteurMontant;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public class DetailFournisseurController {

    @FXML private Label libelleInitialesFournisseur;
    @FXML private Label libelleNomFournisseur;
    @FXML private Label libelleTelephoneFournisseur;
    @FXML private Label libelleAdresseFournisseur;
    @FXML private Label libelleStatutFournisseur;
    @FXML private Label libelleMontantTotalDette;
    @FXML private Label libelleMontantTotalVerse;
    @FXML private Label libelleResteAPayer;
    @FXML private VBox conteneurPaiements;
    @FXML private VBox conteneurProduits;
    @FXML private TabPane tabPane;
    @FXML private Button boutonAjouterOperation;

    private final FournisseurDao fournisseurDao = new FournisseurDao();
    private final OperationFournisseurDao operationFournisseurDao = new OperationFournisseurDao();
    private int idFournisseurCourant;
    private Fournisseur fournisseurCourant;

    @FXML
    private void initialize() {
        chargerFicheFournisseur();
    }

    public void initialiserAvecFournisseur(int idFournisseur) {
        this.idFournisseurCourant = idFournisseur;
        chargerFicheFournisseur();
    }

    private void chargerFicheFournisseur() {
        try {
            if (idFournisseurCourant <= 0) {
                List<Fournisseur> liste = fournisseurDao.listerTousAvecTotaux();
                if (liste != null && !liste.isEmpty()) {
                    fournisseurCourant = liste.get(0);
                    idFournisseurCourant = fournisseurCourant.getIdFournisseur();
                }
            } else {
                fournisseurCourant = fournisseurDao.trouverParId(idFournisseurCourant);
            }

            if (fournisseurCourant == null) {
                List<Fournisseur> tous = fournisseurDao.listerTousAvecTotaux();
                if (tous != null && !tous.isEmpty()) {
                    fournisseurCourant = tous.get(0);
                    idFournisseurCourant = fournisseurCourant.getIdFournisseur();
                } else {
                    fournisseurCourant = new Fournisseur();
                    fournisseurCourant.setIdFournisseur(1);
                    fournisseurCourant.setNomComplet("Fournisseur");
                    fournisseurCourant.setTelephone("Non renseigné");
                    fournisseurCourant.setAdresse("Non renseignée");
                    fournisseurCourant.setMontantTotalDette(BigDecimal.ZERO);
                    fournisseurCourant.setMontantTotalVerse(BigDecimal.ZERO);
                }
            }

            libelleInitialesFournisseur.setText(calculerInitiales(fournisseurCourant.getNomComplet()));
            libelleNomFournisseur.setText(fournisseurCourant.getNomComplet());
            libelleTelephoneFournisseur.setText(fournisseurCourant.getTelephone() == null || fournisseurCourant.getTelephone().isEmpty()
                    ? "Téléphone non renseigné" : fournisseurCourant.getTelephone());
            libelleAdresseFournisseur.setText(fournisseurCourant.getAdresse() == null || fournisseurCourant.getAdresse().isEmpty()
                    ? "Adresse non renseignée" : fournisseurCourant.getAdresse());

            String statut = fournisseurCourant.getStatut();
            if (statut == null || statut.isEmpty()) statut = "Soldé";
            libelleStatutFournisseur.setText(statut);
            libelleStatutFournisseur.getStyleClass().removeAll("badgeSolde", "badgeEnCours", "badgeNeutre");
            if ("Soldé".equalsIgnoreCase(statut)) {
                libelleStatutFournisseur.getStyleClass().add("badgeSolde");
            } else if ("En cours".equalsIgnoreCase(statut)) {
                libelleStatutFournisseur.getStyleClass().add("badgeEnCours");
            } else {
                libelleStatutFournisseur.getStyleClass().add("badgeNeutre");
            }

            BigDecimal totalDette = fournisseurCourant.getMontantTotalDette() != null ? fournisseurCourant.getMontantTotalDette() : BigDecimal.ZERO;
            BigDecimal totalVerse = fournisseurCourant.getMontantTotalVerse() != null ? fournisseurCourant.getMontantTotalVerse() : BigDecimal.ZERO;
            BigDecimal reste = fournisseurCourant.getResteAPayer() != null ? fournisseurCourant.getResteAPayer() : BigDecimal.ZERO;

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
        } catch (Exception erreur) {
            erreur.printStackTrace();
        }
    }

    private BigDecimal[] calculerMontantsCycleActuel(List<OperationFournisseur> historiqueComplet) {
        BigDecimal montantDette = BigDecimal.ZERO;
        BigDecimal montantVerse = BigDecimal.ZERO;

        if (fournisseurCourant != null && "Soldé".equals(fournisseurCourant.getStatut())) {
            return new BigDecimal[] { BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO };
        }

        if (historiqueComplet == null || historiqueComplet.isEmpty()) {
            return new BigDecimal[] { BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO };
        }

        List<OperationFournisseur> historiqueChronologique = new java.util.ArrayList<>(historiqueComplet);
        java.util.Collections.reverse(historiqueChronologique);

        LocalDateTime dateDernierSoldeZero = null;
        BigDecimal soldeCourant = BigDecimal.ZERO;
        for (OperationFournisseur op : historiqueChronologique) {
            if (op == null || op.getDateOperation() == null) continue;
            BigDecimal montantOp = op.estOperationProduit()
                    ? op.getMontantProduits()
                    : (op.getMontantPaye() == null ? BigDecimal.ZERO : op.getMontantPaye());
            if (op.estOperationProduit()) {
                soldeCourant = soldeCourant.add(montantOp);
            } else {
                soldeCourant = soldeCourant.subtract(montantOp);
            }
            if (soldeCourant.compareTo(BigDecimal.ZERO) == 0) {
                dateDernierSoldeZero = op.getDateOperation();
            }
        }

        for (OperationFournisseur op : historiqueChronologique) {
            if (op == null || op.getDateOperation() == null) continue;
            if (dateDernierSoldeZero != null && !op.getDateOperation().isAfter(dateDernierSoldeZero)) continue;
            if (op.estOperationProduit()) {
                montantDette = montantDette.add(op.getMontantProduits());
            } else {
                montantVerse = montantVerse.add(op.getMontantPaye() == null ? BigDecimal.ZERO : op.getMontantPaye());
            }
        }

        if (dateDernierSoldeZero == null) {
            montantDette = BigDecimal.ZERO;
            montantVerse = BigDecimal.ZERO;
            for (OperationFournisseur op : historiqueChronologique) {
                if (op.estOperationProduit()) {
                    montantDette = montantDette.add(op.getMontantProduits());
                } else {
                    montantVerse = montantVerse.add(op.getMontantPaye() == null ? BigDecimal.ZERO : op.getMontantPaye());
                }
            }
        }

        BigDecimal reste = montantDette.subtract(montantVerse);
        return new BigDecimal[] { montantDette, montantVerse, reste };
    }

    private void chargerHistorique() throws SQLException {
        List<OperationFournisseur> historiqueComplet = operationFournisseurDao.listerHistoriqueParFournisseur(idFournisseurCourant);
        List<OperationFournisseur> historiqueChrono = new java.util.ArrayList<>();
        if (historiqueComplet != null) {
            historiqueChrono.addAll(historiqueComplet);
            java.util.Collections.reverse(historiqueChrono);
        }

        conteneurPaiements.getChildren().clear();
        conteneurProduits.getChildren().clear();

        // === Onglet Paiements : cycles de dettes et historique complet ===
        List<DebtCycle> dettesEnCours = new java.util.ArrayList<>();
        List<DebtCycle> dettesSoldees = new java.util.ArrayList<>();
        DebtCycle cycleActuel = null;
        BigDecimal soldeCycle = BigDecimal.ZERO;

        for (OperationFournisseur op : historiqueChrono) {
            if (op == null) continue;
            if (op.estOperationProduit()) {
                if (cycleActuel == null) {
                    cycleActuel = new DebtCycle();
                    cycleActuel.dateDebut = op.getDateOperation();
                }
                cycleActuel.montantDette = cycleActuel.montantDette.add(op.getMontantProduits());
                cycleActuel.operations.add(op);
                soldeCycle = soldeCycle.add(op.getMontantProduits());
                continue;
            }
            if (cycleActuel == null) continue;
            BigDecimal montantPaye = op.getMontantPaye() == null ? BigDecimal.ZERO : op.getMontantPaye();
            cycleActuel.montantAvance = cycleActuel.montantAvance.add(montantPaye);
            cycleActuel.paiements.add(op);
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
            Label vide = new Label("Aucune dette enregistrée pour ce fournisseur.");
            vide.getStyleClass().add("texteMuted");
            vide.setPadding(new Insets(16, 16, 16, 16));
            conteneurPaiements.getChildren().add(vide);
        }

        // === Onglet Produits : cartes par opération ===
        boolean aDesProduits = false;
        if (historiqueComplet != null) {
            for (OperationFournisseur op : historiqueComplet) {
                if (op != null && op.estOperationProduit() && op.getLignesProduits() != null && !op.getLignesProduits().isEmpty()) {
                    aDesProduits = true;
                    conteneurProduits.getChildren().add(construireCarteOperationProduit(op));
                }
            }
        }
        if (!aDesProduits) {
            Label messageVide = new Label("Aucun produit acheté enregistré pour ce fournisseur.");
            messageVide.getStyleClass().add("texteMuted");
            messageVide.setPadding(new Insets(16, 16, 16, 16));
            conteneurProduits.getChildren().add(messageVide);
        }
    }

    private VBox construireTableauHistoriqueOperations(List<OperationFournisseur> historique) {
        VBox bloc = new VBox(8);
        bloc.setPadding(new Insets(10, 0, 10, 0));

        HBox enteteTitre = new HBox(10);
        enteteTitre.setAlignment(Pos.CENTER_LEFT);
        Label titre = new Label("Historique chronologique des opérations");
        titre.getStyleClass().add("titreSectionSimple");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label indication = new Label("Cliquez sur une ligne pour voir le détail des articles");
        indication.getStyleClass().add("texteIndication");

        enteteTitre.getChildren().addAll(titre, spacer, indication);
        bloc.getChildren().add(enteteTitre);

        GridPane entete = new GridPane();
        entete.getStyleClass().add("tableauDetteHeader");
        entete.setHgap(8);
        ColumnConstraints c0 = new ColumnConstraints(); c0.setPercentWidth(14);
        ColumnConstraints c1 = new ColumnConstraints(); c1.setPercentWidth(12);
        ColumnConstraints c2 = new ColumnConstraints(); c2.setPercentWidth(42);
        ColumnConstraints c3 = new ColumnConstraints(); c3.setPercentWidth(16);
        ColumnConstraints c4 = new ColumnConstraints(); c4.setPercentWidth(16);
        entete.getColumnConstraints().addAll(c0, c1, c2, c3, c4);

        Label hDate = new Label("DATE"); hDate.getStyleClass().add("tableauDetteHeaderLabel");
        Label hType = new Label("TYPE"); hType.getStyleClass().add("tableauDetteHeaderLabel");
        Label hDetail = new Label("DÉTAIL"); hDetail.getStyleClass().add("tableauDetteHeaderLabel");
        Label hMontant = new Label("MONTANT"); hMontant.getStyleClass().add("tableauDetteHeaderLabel");
        Label hSolde = new Label("SOLDE APRÈS"); hSolde.getStyleClass().add("tableauDetteHeaderLabel");
        entete.addRow(0, hDate, hType, hDetail, hMontant, hSolde);
        bloc.getChildren().add(entete);

        VBox listeLignes = new VBox(0);
        for (OperationFournisseur op : historique) {
            listeLignes.getChildren().add(construireLigneOperationSimple(op));
        }
        bloc.getChildren().add(listeLignes);

        return bloc;
    }

    private VBox construireLigneOperationSimple(OperationFournisseur operation) {
        VBox conteneurLigne = new VBox();

        GridPane ligneResume = new GridPane();
        ligneResume.getStyleClass().add("ligneHistorique");
        ColumnConstraints c0 = new ColumnConstraints(); c0.setPercentWidth(14);
        ColumnConstraints c1 = new ColumnConstraints(); c1.setPercentWidth(12);
        ColumnConstraints c2 = new ColumnConstraints(); c2.setPercentWidth(42);
        ColumnConstraints c3 = new ColumnConstraints(); c3.setPercentWidth(16);
        ColumnConstraints c4 = new ColumnConstraints(); c4.setPercentWidth(16);
        ligneResume.getColumnConstraints().addAll(c0, c1, c2, c3, c4);
        ligneResume.setPadding(new Insets(11, 6, 11, 6));

        Label date = new Label(FormatteurMontant.formaterDate(operation.getDateOperation()));
        date.getStyleClass().add("texteMuted");

        boolean estPaiement = !operation.estOperationProduit();
        Label type = new Label(estPaiement ? "Paiement" : "Produit");
        type.getStyleClass().add(estPaiement ? "typeHistoriquePaiement" : "typeHistoriqueProduit");

        Label detail;
        boolean aDesProduits = !estPaiement && operation.getLignesProduits() != null && !operation.getLignesProduits().isEmpty();
        Label chevron = new Label(aDesProduits ? "›" : "");
        chevron.getStyleClass().add("chevronHistorique");

        if (estPaiement) {
            String mode = operation.getModePaiement();
            detail = new Label(mode == null || mode.isEmpty() ? "Espèces" : mode);
        } else if (aDesProduits) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < operation.getLignesProduits().size(); i++) {
                LigneProduit lp = operation.getLignesProduits().get(i);
                if (i > 0) sb.append(", ");
                sb.append(lp.getNomProduit()).append(" (×").append(lp.getQuantite()).append(")");
            }
            detail = new Label(sb.toString());
        } else {
            detail = new Label("Achat produits");
        }
        detail.getStyleClass().add("texteDetailHistorique");
        HBox blocDetail = new HBox(6, chevron, detail);

        String texteMontant = estPaiement
                ? "+" + FormatteurMontant.formaterMontant(operation.getMontantPaye())
                : FormatteurMontant.formaterMontant(operation.getMontantProduits());
        Label montant = new Label(texteMontant);
        montant.getStyleClass().add(estPaiement ? "montantHistoriquePositif" : "montantHistorique");

        Label solde = new Label(FormatteurMontant.formaterMontant(operation.getSoldeApresOperation()));
        solde.getStyleClass().add("montantHistorique");

        ligneResume.add(date, 0, 0);
        ligneResume.add(type, 1, 0);
        ligneResume.add(blocDetail, 2, 0);
        ligneResume.add(montant, 3, 0);
        ligneResume.add(solde, 4, 0);

        conteneurLigne.getChildren().add(ligneResume);

        if (aDesProduits) {
            VBox panneauDetailProduits = construirePanneauDetailProduits(operation);
            panneauDetailProduits.setVisible(false);
            panneauDetailProduits.setManaged(false);
            conteneurLigne.getChildren().add(panneauDetailProduits);

            ligneResume.setOnMouseClicked(evenement -> {
                boolean ouvert = panneauDetailProduits.isVisible();
                panneauDetailProduits.setVisible(!ouvert);
                panneauDetailProduits.setManaged(!ouvert);
                chevron.setRotate(ouvert ? 0 : 90);
            });
            ligneResume.getStyleClass().add("ligneHistoriqueCliquable");
            Tooltip.install(ligneResume, new Tooltip("Cliquez pour afficher le détail des articles"));
        }

        return conteneurLigne;
    }

    // ========== Cartes Produits (onglet Produits) ==========

    private VBox construireCarteOperationProduit(OperationFournisseur operation) {
        VBox carte = new VBox(0);
        carte.getStyleClass().add("carteProduitsVendus");

        HBox enteteDate = new HBox(10);
        enteteDate.setAlignment(Pos.CENTER_LEFT);
        enteteDate.getStyleClass().add("enteteCarteProduit");
        enteteDate.setPadding(new Insets(10, 14, 10, 14));

        String dateStr = FormatteurMontant.formaterDateHeure(operation.getDateOperation());
        Label lblDate = new Label("Opération du " + dateStr);
        lblDate.getStyleClass().add("titreCarteProduit");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        int nbArticles = operation.getLignesProduits().size();
        Label lblNbArticles = new Label(nbArticles + (nbArticles > 1 ? " articles" : " article"));
        lblNbArticles.getStyleClass().add("badgeArticlesProduit");

        enteteDate.getChildren().addAll(lblDate, spacer, lblNbArticles);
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
        ligneTotal.setAlignment(Pos.CENTER_RIGHT);
        ligneTotal.getStyleClass().add("piedCarteProduit");
        ligneTotal.setPadding(new Insets(10, 14, 10, 14));

        Label lblTotalLib = new Label("Total opération :");
        lblTotalLib.getStyleClass().add("libelleTotalProduit");
        Label lblTotalVal = new Label(FormatteurMontant.formaterMontantAvecDevise(operation.getMontantProduits()));
        lblTotalVal.getStyleClass().add("valeurTotalProduit");
        ligneTotal.getChildren().addAll(lblTotalLib, lblTotalVal);
        carte.getChildren().add(ligneTotal);

        return carte;
    }

    // ========== Cycles de Dettes (onglet Paiements) ==========

    private void appliquerContraintesColonnesDette(GridPane grille) {
        grille.getColumnConstraints().clear();
        ColumnConstraints c0 = new ColumnConstraints(); c0.setPercentWidth(12);
        ColumnConstraints c1 = new ColumnConstraints(); c1.setPercentWidth(9);
        ColumnConstraints c2 = new ColumnConstraints(); c2.setPercentWidth(18);
        ColumnConstraints c3 = new ColumnConstraints(); c3.setPercentWidth(19);
        ColumnConstraints c4 = new ColumnConstraints(); c4.setPercentWidth(19);
        ColumnConstraints c5 = new ColumnConstraints(); c5.setPercentWidth(14);
        ColumnConstraints c6 = new ColumnConstraints(); c6.setPercentWidth(9);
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
            boolean estDerniere = (i == dettesEnCours.size() - 1);
            GridPane ligne = construireLigneCycle(cycle, true, estDerniere);
            bloc.getChildren().add(ligne);
        }
        return bloc;
    }

    private VBox construireBlocDettesSoldees(List<DebtCycle> dettesSoldees) {
        VBox bloc = new VBox(0);
        bloc.setPadding(new Insets(10, 0, 10, 0));

        HBox enteteTitre = new HBox(10);
        enteteTitre.setAlignment(Pos.CENTER_LEFT);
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
            boolean estDerniere = (i == dettesSoldees.size() - 1);

            VBox ligneAccordion = new VBox(0);
            GridPane ligne = construireLigneCycle(cycle, false, estDerniere);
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
                boxStatut.setAlignment(Pos.CENTER_LEFT);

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
        if (estDerniereLigne) ligne.getStyleClass().add("derniereLigneDette");
        ligne.setHgap(8);
        appliquerContraintesColonnesDette(ligne);

        String date = cycle.dateDebut == null ? "—" : cycle.dateDebut.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String heure = cycle.dateDebut == null ? "—" : cycle.dateDebut.toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));

        Label lblDate = new Label(date); lblDate.getStyleClass().add("tableauDetteCell");
        Label lblHeure = new Label(heure); lblHeure.getStyleClass().add("tableauDetteCell");
        Label lblType = new Label("Paiement"); lblType.getStyleClass().add("badgeTypeDette");
        Label lblDette = new Label(FormatteurMontant.formaterMontantAvecDevise(cycle.montantDette)); lblDette.getStyleClass().add("tableauDetteMontant");
        Label lblAvance = new Label(FormatteurMontant.formaterMontantAvecDevise(cycle.montantAvance)); lblAvance.getStyleClass().add("tableauDetteMontant");
        Label lblReste = new Label(FormatteurMontant.formaterMontantAvecDevise(cycle.reste)); lblReste.getStyleClass().add("tableauDetteMontantWarn");
        Label lblStatut = new Label(enCours ? "En cours" : "Soldée"); lblStatut.getStyleClass().add(enCours ? "badgeEnCours" : "badgeSolde");

        ligne.add(lblDate, 0, 0);
        ligne.add(lblHeure, 1, 0);
        ligne.add(lblType, 2, 0);
        ligne.add(lblDette, 3, 0);
        ligne.add(lblAvance, 4, 0);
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
        for (OperationFournisseur paiement : cycle.paiements) {
            BigDecimal montantPaye = (paiement == null || paiement.getMontantPaye() == null) ? BigDecimal.ZERO : paiement.getMontantPaye();
            resteCalcul = resteCalcul.subtract(montantPaye);
            if (resteCalcul.compareTo(BigDecimal.ZERO) < 0) resteCalcul = BigDecimal.ZERO;

            String dateP = (paiement == null || paiement.getDateOperation() == null) ? "—" : paiement.getDateOperation().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            String heureP = (paiement == null || paiement.getDateOperation() == null) ? "—" : paiement.getDateOperation().toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));

            Label lDate = new Label(dateP); lDate.getStyleClass().add("tableauDetteCell");
            Label lHeure = new Label(heureP); lHeure.getStyleClass().add("tableauDetteCell");
            Label lType = new Label("Paiement"); lType.getStyleClass().add("typeDettePaiement");
            Label lDette = new Label(FormatteurMontant.formaterMontantAvecDevise(cycle.montantDette)); lDette.getStyleClass().add("tableauDetteMontant");
            Label lAvance = new Label(FormatteurMontant.formaterMontantAvecDevise(montantPaye)); lAvance.getStyleClass().add("tableauDetteMontant");
            Label lRestant = new Label(FormatteurMontant.formaterMontantAvecDevise(resteCalcul)); lRestant.getStyleClass().add("tableauDetteMontantWarn");
            String modeStr = (paiement == null || paiement.getModePaiement() == null || paiement.getModePaiement().isEmpty()) ? "Espèces" : paiement.getModePaiement();
            Label lMode = new Label(modeStr); lMode.getStyleClass().add("tableauDetteCell");

            tableau.addRow(rowIdx, lDate, lHeure, lType, lDette, lAvance, lRestant, lMode);
            rowIdx++;
        }
        return tableau;
    }

    // ========== Inner class ==========

    private static final class DebtCycle {
        private LocalDateTime dateDebut;
        private BigDecimal montantDette = BigDecimal.ZERO;
        private BigDecimal montantAvance = BigDecimal.ZERO;
        private BigDecimal reste = BigDecimal.ZERO;
        private final java.util.List<OperationFournisseur> operations = new java.util.ArrayList<>();
        private final java.util.List<OperationFournisseur> paiements = new java.util.ArrayList<>();
    }

    // ========== Panneau detail produits (accordion) ==========

    private VBox construirePanneauDetailProduits(OperationFournisseur operation) {
        VBox panneau = new VBox(2);
        panneau.getStyleClass().add("panneauDetailProduits");
        panneau.setPadding(new Insets(8, 20, 10, 46));

        GridPane enTete = new GridPane();
        enTete.setHgap(10);
        Label libelleProduit = new Label("Produit"); libelleProduit.getStyleClass().add("enTeteSousTableau");
        Label libellePrix = new Label("Prix unit."); libellePrix.getStyleClass().add("enTeteSousTableau");
        Label libelleQte = new Label("Qte"); libelleQte.getStyleClass().add("enTeteSousTableau");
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
        Label libelleLigneTotal = new Label("Total operation");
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

    // ========== Actions ==========

    @FXML
    private void gererClicRetour() {
        MainLayoutController.getInstance().afficherListeFournisseurs();
    }

    @FXML
    private void gererClicModifier() {
        FenetreModaleUtil.ouvrirFormulaireFournisseur(fournisseurCourant);
        chargerFicheFournisseur();
    }

    @FXML
    private void gererClicAjouterOperation() {
        FenetreModaleUtil.ouvrirFormulaireOperation(false, idFournisseurCourant);
        chargerFicheFournisseur();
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
