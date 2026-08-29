package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.dao.ClientDao;
import com.entreprise.gesdette.dao.FournisseurDao;
import com.entreprise.gesdette.dao.TableauDeBordDao;
import com.entreprise.gesdette.model.ActiviteRecente;
import com.entreprise.gesdette.util.FormatteurMontant;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

public class TableauDeBordController {

    @FXML private Label libelleDateJour;
    @FXML private Label libelleNombreClientsDebiteurs;
    @FXML private Label libelleNombreFournisseursCreanciers;
    @FXML private Label libelleMontantDettesClients;
    @FXML private Label libelleMontantDettesFournisseurs;
    @FXML private Region segmentCreancesClients;
    @FXML private Region segmentDettesFournisseurs;
    @FXML private Label libelleLegendeCreances;
    @FXML private Label libelleLegendeDettes;
    @FXML private Label libelleSoldeNet;
    @FXML private VBox conteneurActiviteRecente;
    @FXML private Button boutonPagePrecedente;
    @FXML private Button boutonPageSuivante;
    @FXML private Label libellePaginationNumero;
    @FXML private Label libelleInfoPagination;

    private final ClientDao clientDao = new ClientDao();
    private final FournisseurDao fournisseurDao = new FournisseurDao();
    private final TableauDeBordDao tableauDeBordDao = new TableauDeBordDao();

    private static final int NOMBRE_OPERATIONS_PAR_PAGE = 10;
    private int pageCourante = 0;
    private int totalPages = 1;
    private int totalOperations = 0;

    @FXML
    private void initialize() {
        try {
            afficherDateDuJour();
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            chargerIndicateurs();
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            chargerActiviteRecente();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void afficherDateDuJour() {
        DateTimeFormatter formatDate = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);
        String dateFormatee = LocalDate.now().format(formatDate);
        libelleDateJour.setText(capitaliserPremiereLettre(dateFormatee));
    }

    private void chargerIndicateurs() {
        try {
            int nombreClientsDebiteurs = clientDao.compterClientsEnCours();
            int nombreFournisseursCreanciers = fournisseurDao.compterFournisseursEnCours();
            BigDecimal montantDettesClients = clientDao.calculerMontantTotalDettesClients();
            BigDecimal montantDettesFournisseurs = fournisseurDao.calculerMontantTotalDettesFournisseurs();

            if (libelleNombreClientsDebiteurs != null) libelleNombreClientsDebiteurs.setText(String.valueOf(nombreClientsDebiteurs));
            if (libelleNombreFournisseursCreanciers != null) libelleNombreFournisseursCreanciers.setText(String.valueOf(nombreFournisseursCreanciers));
            if (libelleMontantDettesClients != null) libelleMontantDettesClients.setText(FormatteurMontant.formaterMontant(montantDettesClients));
            if (libelleMontantDettesFournisseurs != null) libelleMontantDettesFournisseurs.setText(FormatteurMontant.formaterMontant(montantDettesFournisseurs));

            afficherPositionNette(montantDettesClients, montantDettesFournisseurs);
        } catch (Exception erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
        }
    }

    private void afficherPositionNette(BigDecimal montantCreancesClients, BigDecimal montantDettesFournisseurs) {
        if (montantCreancesClients == null) montantCreancesClients = BigDecimal.ZERO;
        if (montantDettesFournisseurs == null) montantDettesFournisseurs = BigDecimal.ZERO;

        BigDecimal totalPosition = montantCreancesClients.add(montantDettesFournisseurs);
        double proportionCreances = totalPosition.signum() == 0
                ? 0.5
                : montantCreancesClients.doubleValue() / totalPosition.doubleValue();

        if (segmentCreancesClients != null && segmentDettesFournisseurs != null) {
            HBox.setHgrow(segmentCreancesClients, Priority.ALWAYS);
            HBox.setHgrow(segmentDettesFournisseurs, Priority.ALWAYS);
            segmentCreancesClients.prefWidthProperty().unbind();
            segmentDettesFournisseurs.prefWidthProperty().unbind();
            segmentCreancesClients.setStyle("-fx-pref-width: " + (proportionCreances * 100) + "%;");
        }

        if (libelleLegendeCreances != null) libelleLegendeCreances.setText(FormatteurMontant.formaterMontant(montantCreancesClients));
        if (libelleLegendeDettes != null) libelleLegendeDettes.setText(FormatteurMontant.formaterMontant(montantDettesFournisseurs));

        if (libelleSoldeNet != null) {
            BigDecimal soldeNet = montantCreancesClients.subtract(montantDettesFournisseurs);
            String signe = soldeNet.signum() >= 0 ? "+" : "";
            libelleSoldeNet.setText(signe + FormatteurMontant.formaterMontant(soldeNet));
            libelleSoldeNet.getStyleClass().removeAll("texteSoldePositif", "texteSoldeNegatif");
            libelleSoldeNet.getStyleClass().add(soldeNet.signum() >= 0 ? "texteSoldePositif" : "texteSoldeNegatif");
        }
    }

    @FXML
    private void gererPagePrecedente() {
        if (pageCourante > 0) {
            pageCourante--;
            chargerActiviteRecente();
        }
    }

    @FXML
    private void gererPageSuivante() {
        if (pageCourante < totalPages - 1) {
            pageCourante++;
            chargerActiviteRecente();
        }
    }

    private void chargerActiviteRecente() {
        try {
            totalOperations = tableauDeBordDao.compterTotalActivitesRecentes();
            totalPages = Math.max(1, (int) Math.ceil((double) totalOperations / NOMBRE_OPERATIONS_PAR_PAGE));

            if (pageCourante >= totalPages) {
                pageCourante = totalPages - 1;
            }
            if (pageCourante < 0) {
                pageCourante = 0;
            }

            int offset = pageCourante * NOMBRE_OPERATIONS_PAR_PAGE;
            List<ActiviteRecente> listeActivite = tableauDeBordDao.listerActiviteRecente(NOMBRE_OPERATIONS_PAR_PAGE, offset);
            
            if (conteneurActiviteRecente != null) {
                conteneurActiviteRecente.getChildren().clear();
                for (ActiviteRecente activite : listeActivite) {
                    conteneurActiviteRecente.getChildren().add(construireLigneActivite(activite));
                }
            }

            // Mise à jour de l'affichage de pagination
            if (boutonPagePrecedente != null) {
                boutonPagePrecedente.setDisable(pageCourante == 0);
            }
            if (boutonPageSuivante != null) {
                boutonPageSuivante.setDisable(pageCourante >= totalPages - 1);
            }
            if (libellePaginationNumero != null) {
                libellePaginationNumero.setText("Page " + (pageCourante + 1) + " / " + totalPages);
            }
            if (libelleInfoPagination != null) {
                int fin = Math.min(offset + listeActivite.size(), totalOperations);
                int debut = totalOperations == 0 ? 0 : offset + 1;
                libelleInfoPagination.setText("Affichage " + debut + "-" + fin + " sur " + totalOperations + " opérations");
            }
        } catch (Exception erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
        }
    }

    private HBox construireLigneActivite(ActiviteRecente activite) {
        HBox ligneActivite = new HBox(11);
        ligneActivite.getStyleClass().add("ligneActiviteRecente");
        ligneActivite.setPadding(new Insets(9, 4, 9, 4));

        Label icone = new Label(activite.estUnPaiement() ? "€" : "▣");
        icone.getStyleClass().add(activite.estUnPaiement() ? "iconeActivitePaiement" : "iconeActiviteProduit");

        VBox blocTexte = new VBox(1);
        Label nomTiers = new Label(activite.getNomTiers());
        nomTiers.getStyleClass().add("nomActiviteRecente");
        String descriptionTypee = (activite.estUnPaiement() ? "Paiement" : "Produit")
                + (activite.getDescriptionCourte() != null ? " · " + activite.getDescriptionCourte() : "");
        Label description = new Label(descriptionTypee);
        description.getStyleClass().add("sousTexteActiviteRecente");
        blocTexte.getChildren().addAll(nomTiers, description);

        Region espaceExtensible = new Region();
        HBox.setHgrow(espaceExtensible, Priority.ALWAYS);

        String signeMontant = activite.estUnPaiement() ? "+" : "";
        Label montant = new Label(signeMontant + FormatteurMontant.formaterMontant(activite.getMontant()));
        montant.getStyleClass().add(activite.estUnPaiement() ? "montantActivitePositif" : "montantActivite");

        ligneActivite.getChildren().addAll(icone, blocTexte, espaceExtensible, montant);
        return ligneActivite;
    }

    private String capitaliserPremiereLettre(String texte) {
        if (texte == null || texte.isEmpty()) return texte;
        return Character.toUpperCase(texte.charAt(0)) + texte.substring(1);
    }
}
