package com.entreprise.gesdette.controller;

import com.entreprise.gesdette.dao.ClientDao;
import com.entreprise.gesdette.dao.FournisseurDao;
import com.entreprise.gesdette.dao.OperationClientDao;
import com.entreprise.gesdette.dao.OperationFournisseurDao;
import com.entreprise.gesdette.model.*;
import com.entreprise.gesdette.util.FormatteurMontant;
import com.entreprise.gesdette.util.SessionUtilisateur;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class FormulaireOperationController {

    @FXML private Label libelleTitreFormulaire;
    @FXML private Label libelleTiers;
    @FXML private ComboBox<Object> listeDeroulanteTiers;
    @FXML private ComboBox<String> champRechercheProduit;
    @FXML private ToggleButton boutonTypeProduit;
    @FXML private ToggleButton boutonTypePaiement;
    @FXML private VBox blocProduit;
    @FXML private VBox blocPaiement;
    @FXML private GridPane grilleLignesProduits;
    @FXML private Label libelleNombreProduits;
    @FXML private Label libelleTotalPanier;
    @FXML private TextField champMontantPaye;
    @FXML private ComboBox<String> listeDeroulanteModePaiement;
    @FXML private Label libelleResteActuel;
    @FXML private Label libelleResteApresPaiement;
    @FXML private Label libelleErreurFormulaire;

    private final ClientDao clientDao = new ClientDao();
    private final FournisseurDao fournisseurDao = new FournisseurDao();
    private final OperationClientDao operationClientDao = new OperationClientDao();
    private final OperationFournisseurDao operationFournisseurDao = new OperationFournisseurDao();

    private final List<Object> tousLesTiersDisponibles = new ArrayList<>();
    private final ObservableList<String> produitsSuggestion = FXCollections.observableArrayList(
            "Ciment", "Sable", "Briques", "Carrelage", "Peinture", "Bois", "Tuile",
            "PVC", "RDC", "Béton", "Câble", "Vis", "Plaque", "Poutre", "Bouteille", "Eau"
    );
    private boolean concerneUnClient = true;
    private int ligneSuivanteIndexGrille = 1; // la ligne 0 est l'en-tête de colonnes
    private final List<LigneFormulaireProduit> lignesSaisies = new ArrayList<>();
    private final ToggleGroup groupeBasculeType = new ToggleGroup();
    private Object tiersActuellementSelectionne = null;
    private boolean enTrainDeFiltrer = false;

    /** Représente une ligne de saisie produit dans le panier (formulaire). */
    private class LigneFormulaireProduit {
        TextField champNomProduit = new TextField();
        TextField champPrixUnitaire = new TextField();
        TextField champQuantite = new TextField();
        Label libelleMontantLigne = new Label("0");
        Button boutonSupprimerLigne = new Button("✕");
    }

    @FXML
    private void initialize() {
        if (boutonTypeProduit != null && boutonTypePaiement != null) {
            boutonTypeProduit.setToggleGroup(groupeBasculeType);
            boutonTypePaiement.setToggleGroup(groupeBasculeType);
            boutonTypeProduit.setOnAction(e -> basculerVersProduit());
            boutonTypePaiement.setOnAction(e -> basculerVersPaiement());
        }

        if (listeDeroulanteTiers != null) {
            listeDeroulanteTiers.setEditable(true);
            listeDeroulanteTiers.setItems(FXCollections.observableArrayList());

            listeDeroulanteTiers.setConverter(new javafx.util.StringConverter<>() {
                @Override
                public String toString(Object tiers) {
                    return obtenirNomTiers(tiers);
                }
                @Override
                public Object fromString(String texte) {
                    return trouverTiersParNom(texte);
                }
            });

            listeDeroulanteTiers.getSelectionModel().selectedItemProperty().addListener((o, ancien, nouveau) -> {
                if (!enTrainDeFiltrer && nouveau != null) {
                    tiersActuellementSelectionne = nouveau;
                }
                mettreAJourResteAffiche();
                verifierAutorisationPaiement();
            });

            if (listeDeroulanteTiers.getEditor() != null) {
                listeDeroulanteTiers.getEditor().textProperty().addListener((observable, ancienTexte, nouveauTexte) -> {
                    if (nouveauTexte != null && listeDeroulanteTiers.getEditor().isFocused()) {
                        filtrerTiersSelonTexte(nouveauTexte);
                    }
                });
            }
        }

        if (champRechercheProduit != null) {
            champRechercheProduit.setItems(produitsSuggestion);
            champRechercheProduit.setEditable(true);
            if (champRechercheProduit.getEditor() != null) {
                champRechercheProduit.getEditor().textProperty().addListener((observable, ancienTexte, nouveauTexte) -> {
                    if (nouveauTexte != null) {
                        filtrerProduitsSuggere(nouveauTexte);
                    }
                });
                champRechercheProduit.getEditor().setOnAction(e -> gererAjoutProduitDepuisRecherche());
            }
            champRechercheProduit.setOnAction(e -> gererAjoutProduitDepuisRecherche());
        }

        if (listeDeroulanteModePaiement != null) {
            listeDeroulanteModePaiement.setItems(FXCollections.observableArrayList("Espèces", "Mobile Money", "Virement"));
            listeDeroulanteModePaiement.getSelectionModel().selectFirst();
        }

        if (champMontantPaye != null) {
            champMontantPaye.textProperty().addListener((o, a, n) -> mettreAJourResteApresSaisie());
        }

        ajouterNouvelleLigneProduit();
    }

    public void initialiser(boolean concerneUnClient, int idTiersPreselectionne) {
        this.concerneUnClient = concerneUnClient;
        libelleTitreFormulaire.setText(concerneUnClient ? "Ajouter une opération client" : "Ajouter une opération fournisseur");
        libelleTiers.setText(concerneUnClient ? "Client concerné" : "Fournisseur concerné");
        chargerListeTiers();

        if (idTiersPreselectionne != -1) {
            for (Object tiers : tousLesTiersDisponibles) {
                if (obtenirIdTiers(tiers) == idTiersPreselectionne) {
                    listeDeroulanteTiers.getSelectionModel().select(tiers);
                    tiersActuellementSelectionne = tiers;
                    break;
                }
            }
            // Verrouille le tiers pré-sélectionné sans griser le champ
            // (setDisable(true) appliquait le style "désactivé" de JavaFX,
            // ce qui rendait le nom illisible/grisé).
            listeDeroulanteTiers.setEditable(false);
            listeDeroulanteTiers.setFocusTraversable(false);
            listeDeroulanteTiers.setMouseTransparent(true);
        } else if (!tousLesTiersDisponibles.isEmpty()) {
            Object premierTiers = tousLesTiersDisponibles.get(0);
            listeDeroulanteTiers.getSelectionModel().select(premierTiers);
            tiersActuellementSelectionne = premierTiers;
        }
        mettreAJourResteAffiche();
    }

    private Object obtenirTiersSelectionne() {
        if (tiersActuellementSelectionne != null) return tiersActuellementSelectionne;
        if (listeDeroulanteTiers == null) return null;
        Object selection = listeDeroulanteTiers.getSelectionModel().getSelectedItem();
        if (selection == null) {
            selection = listeDeroulanteTiers.getValue();
        }
        if (selection instanceof String str) {
            selection = trouverTiersParNom(str);
        }
        if (selection == null && listeDeroulanteTiers.getEditor() != null) {
            selection = trouverTiersParNom(listeDeroulanteTiers.getEditor().getText());
        }
        return selection;
    }

    private void mettreAJourResteAffiche() {
        if (listeDeroulanteTiers == null) return;
        Object tiers = obtenirTiersSelectionne();
        if (tiers == null) {
            if (libelleResteActuel != null) libelleResteActuel.setText("—");
            if (libelleResteApresPaiement != null) libelleResteApresPaiement.setText("—");
            return;
        }

        BigDecimal reste = BigDecimal.ZERO;
        if (tiers instanceof Client client) {
            reste = client.getResteAPayer();
        } else if (tiers instanceof Fournisseur fournisseur) {
            reste = fournisseur.getResteAPayer();
        }

        if (libelleResteActuel != null) libelleResteActuel.setText(FormatteurMontant.formaterMontantAvecDevise(reste));
        mettreAJourResteApresSaisie();
        verifierAutorisationPaiement();
    }

    private void verifierAutorisationPaiement() {
        if (listeDeroulanteTiers == null || boutonTypePaiement == null || boutonTypeProduit == null) return;
        Object tiers = obtenirTiersSelectionne();
        boolean paiementAutorise = true;
        if (tiers instanceof Client client) {
            paiementAutorise = !"Soldé".equals(client.getStatut());
        }
        if (!paiementAutorise) {
            boutonTypePaiement.setDisable(true);
            if (boutonTypePaiement.isSelected()) {
                boutonTypeProduit.setSelected(true);
                basculerVersProduit();
            }
            if (libelleErreurFormulaire != null) {
                libelleErreurFormulaire.setText("Paiement impossible : client soldé.");
                libelleErreurFormulaire.setVisible(true);
                libelleErreurFormulaire.setManaged(true);
            }
        } else {
            boutonTypePaiement.setDisable(false);
            if (libelleErreurFormulaire != null && "Paiement impossible : client soldé.".equals(libelleErreurFormulaire.getText())) {
                libelleErreurFormulaire.setVisible(false);
                libelleErreurFormulaire.setManaged(false);
            }
        }
    }

    private static final String PREFIXE_ERREUR_DEPASSEMENT = "Le montant versé dépasse le reste à payer";

    private void mettreAJourResteApresSaisie() {
        if (champMontantPaye == null || listeDeroulanteTiers == null || libelleResteApresPaiement == null) return;
        try {
            String texte = champMontantPaye.getText() == null ? "" : champMontantPaye.getText().trim();
            String texteSansEspaces = texte.replaceAll("\\s+", "");
            BigDecimal montant = texteSansEspaces.isEmpty() ? BigDecimal.ZERO : new BigDecimal(texteSansEspaces);
            Object tiers = obtenirTiersSelectionne();
            BigDecimal resteActuel = BigDecimal.ZERO;
            if (tiers instanceof Client client) resteActuel = client.getResteAPayer();
            else if (tiers instanceof Fournisseur fournisseur) resteActuel = fournisseur.getResteAPayer();

            BigDecimal resteApres = resteActuel.subtract(montant);
            libelleResteApresPaiement.getStyleClass().removeAll("valeurRecapWarn", "valeurRecapDanger");

            if (resteApres.signum() < 0) {
                libelleResteApresPaiement.getStyleClass().add("valeurRecapDanger");
                libelleResteApresPaiement.setText("Dépasse le reste dû");
                afficherErreur(PREFIXE_ERREUR_DEPASSEMENT + " ("
                        + FormatteurMontant.formaterMontantAvecDevise(resteActuel) + ").");
            } else {
                libelleResteApresPaiement.getStyleClass().add("valeurRecapWarn");
                libelleResteApresPaiement.setText(FormatteurMontant.formaterMontantAvecDevise(resteApres));
                if (libelleErreurFormulaire != null && libelleErreurFormulaire.getText() != null
                        && libelleErreurFormulaire.getText().startsWith(PREFIXE_ERREUR_DEPASSEMENT)) {
                    libelleErreurFormulaire.setVisible(false);
                    libelleErreurFormulaire.setManaged(false);
                }
            }
        } catch (Exception e) {
            libelleResteApresPaiement.setText("—");
        }
    }

    private void chargerListeTiers() {
        try {
            tousLesTiersDisponibles.clear();
            if (concerneUnClient) {
                tousLesTiersDisponibles.addAll(clientDao.listerTousAvecTotaux());
            } else {
                tousLesTiersDisponibles.addAll(fournisseurDao.listerTousAvecTotaux());
            }
            tousLesTiersDisponibles.sort(Comparator.comparing(this::obtenirNomTiers, String.CASE_INSENSITIVE_ORDER));
            listeDeroulanteTiers.setItems(FXCollections.observableArrayList(tousLesTiersDisponibles));
        } catch (SQLException erreurBaseDeDonnees) {
            afficherErreur("Impossible de charger la liste.");
        }
    }

    private void filtrerTiersSelonTexte(String texteSaisi) {
        String recherche = texteSaisi == null ? "" : texteSaisi.trim().toLowerCase(Locale.ROOT);

        enTrainDeFiltrer = true;
        ObservableList<Object> resultats = FXCollections.observableArrayList();
        for (Object tiers : tousLesTiersDisponibles) {
            String nom = obtenirNomTiers(tiers).toLowerCase(Locale.ROOT);
            if (recherche.isEmpty() || nom.contains(recherche)) {
                resultats.add(tiers);
            }
        }
        listeDeroulanteTiers.setItems(resultats);
        enTrainDeFiltrer = false;

        if (!resultats.isEmpty() && listeDeroulanteTiers.getEditor().isFocused()) {
            listeDeroulanteTiers.show();
        }

        // Résoudre le tiers depuis le texte saisi
        Object tiersResolu = trouverTiersParNom(texteSaisi);
        if (tiersResolu != null) {
            tiersActuellementSelectionne = tiersResolu;
        }
    }

    private String obtenirNomTiers(Object tiers) {
        if (tiers instanceof Client client) return client.getNomComplet();
        if (tiers instanceof Fournisseur fournisseur) return fournisseur.getNomComplet();
        return "";
    }

    private int obtenirIdTiers(Object tiers) {
        if (tiers instanceof Client client) return client.getIdClient();
        if (tiers instanceof Fournisseur fournisseur) return fournisseur.getIdFournisseur();
        return -1;
    }

    private void basculerVersProduit() {
        if (blocProduit != null) { blocProduit.setVisible(true); blocProduit.setManaged(true); }
        if (blocPaiement != null) { blocPaiement.setVisible(false); blocPaiement.setManaged(false); }
        mettreAJourResteAffiche();
    }

    private void basculerVersPaiement() {
        if (blocProduit != null) { blocProduit.setVisible(false); blocProduit.setManaged(false); }
        if (blocPaiement != null) { blocPaiement.setVisible(true); blocPaiement.setManaged(true); }
        mettreAJourResteAffiche();
    }

    @FXML
    private void gererClicAjouterLigne() {
        ajouterNouvelleLigneProduit();
    }

    @FXML
    private void gererAjoutProduitDepuisRecherche() {
        if (champRechercheProduit == null) return;
        String produitSaisi = champRechercheProduit.getEditor() == null ? "" : champRechercheProduit.getEditor().getText();
        if (produitSaisi == null) {
            return;
        }

        String produitNet = produitSaisi.trim();
        if (produitNet.isEmpty()) {
            afficherErreur("Saisissez un nom de produit.");
            return;
        }

        ajouterNouvelleLigneProduit(produitNet, "0", "1");
        enregistrerProduitSuggestion(produitNet);
        if (champRechercheProduit.getEditor() != null) {
            champRechercheProduit.getEditor().clear();
        }
        champRechercheProduit.hide();
    }

    private void ajouterNouvelleLigneProduit() {
        ajouterNouvelleLigneProduit("", "", "1");
    }

    private void ajouterNouvelleLigneProduit(String nomProduit, String prix, String quantite) {
        if (grilleLignesProduits == null) return;
        LigneFormulaireProduit ligne = new LigneFormulaireProduit();
        ligne.champNomProduit.setText(nomProduit);
        ligne.champPrixUnitaire.setText(prix);
        ligne.champQuantite.setText(quantite);
        ligne.champNomProduit.setPromptText("Nom du produit");
        ligne.champPrixUnitaire.setPromptText("Prix");
        ligne.champQuantite.setPromptText("Qté");
        ligne.champNomProduit.getStyleClass().add("champSaisiePanier");
        ligne.champPrixUnitaire.getStyleClass().add("champSaisiePanier");
        ligne.champQuantite.getStyleClass().add("champSaisiePanier");
        ligne.libelleMontantLigne.getStyleClass().add("montantLignePanier");
        ligne.boutonSupprimerLigne.getStyleClass().add("boutonSupprimerLigne");

        ligne.champPrixUnitaire.textProperty().addListener((o, a, n) -> recalculerLigneEtTotal(ligne));
        ligne.champQuantite.textProperty().addListener((o, a, n) -> recalculerLigneEtTotal(ligne));
        ligne.boutonSupprimerLigne.setOnAction(e -> supprimerLigneProduit(ligne));

        int ligneCourante = ligneSuivanteIndexGrille++;
        grilleLignesProduits.add(ligne.champNomProduit, 0, ligneCourante);
        grilleLignesProduits.add(ligne.champPrixUnitaire, 1, ligneCourante);
        grilleLignesProduits.add(ligne.champQuantite, 2, ligneCourante);
        grilleLignesProduits.add(ligne.libelleMontantLigne, 3, ligneCourante);
        grilleLignesProduits.add(ligne.boutonSupprimerLigne, 4, ligneCourante);

        lignesSaisies.add(ligne);
        recalculerLigneEtTotal(ligne);
    }

    private void supprimerLigneProduit(LigneFormulaireProduit ligne) {
        grilleLignesProduits.getChildren().removeAll(
                ligne.champNomProduit, ligne.champPrixUnitaire, ligne.champQuantite,
                ligne.libelleMontantLigne, ligne.boutonSupprimerLigne);
        lignesSaisies.remove(ligne);
        recalculerTotalPanier();
    }

    private void recalculerLigneEtTotal(LigneFormulaireProduit ligne) {
        BigDecimal montantLigne = calculerMontantLigne(ligne);
        ligne.libelleMontantLigne.setText(FormatteurMontant.formaterMontant(montantLigne));
        recalculerTotalPanier();
    }

    private BigDecimal calculerMontantLigne(LigneFormulaireProduit ligne) {
        try {
            BigDecimal prixUnitaire = new BigDecimal(ligne.champPrixUnitaire.getText().trim());
            int quantite = Integer.parseInt(ligne.champQuantite.getText().trim());
            return prixUnitaire.multiply(BigDecimal.valueOf(quantite));
        } catch (Exception exceptionSaisieInvalide) {
            return BigDecimal.ZERO;
        }
    }

    private void recalculerTotalPanier() {
        BigDecimal total = BigDecimal.ZERO;
        int nombreProduits = 0;
        for (LigneFormulaireProduit ligne : lignesSaisies) {
            BigDecimal montantLigne = calculerMontantLigne(ligne);
            total = total.add(montantLigne);
            try {
                int quantite = Integer.parseInt(ligne.champQuantite.getText() == null ? "0" : ligne.champQuantite.getText().trim());
                if (quantite > 0) {
                    nombreProduits += quantite;
                }
            } catch (Exception ignore) {
                // Ignorer les lignes invalides dans le total
            }
        }
        libelleTotalPanier.setText(FormatteurMontant.formaterMontant(total));
        libelleNombreProduits.setText(nombreProduits + (nombreProduits <= 1 ? " produit" : " produits"));
    }

    private void filtrerProduitsSuggere(String texte) {
        if (texte == null || texte.trim().isEmpty()) {
            champRechercheProduit.setItems(produitsSuggestion);
            return;
        }

        String recherche = texte.trim().toLowerCase(Locale.ROOT);
        ObservableList<String> filtres = FXCollections.observableArrayList();
        for (String produit : produitsSuggestion) {
            if (produit.toLowerCase(Locale.ROOT).contains(recherche)) {
                filtres.add(produit);
            }
        }
        if (filtres.isEmpty()) {
            filtres.add(texte.trim());
        }
        champRechercheProduit.setItems(filtres);
    }

    private void enregistrerProduitSuggestion(String produit) {
        if (produit == null) {
            return;
        }
        String produitNet = produit.trim();
        if (produitNet.isEmpty()) {
            return;
        }
        if (!produitsSuggestion.contains(produitNet)) {
            produitsSuggestion.add(0, produitNet);
        }
        champRechercheProduit.setItems(produitsSuggestion);
    }

    private Object trouverTiersParNom(String texte) {
        if (texte == null || texte.isBlank()) return null;
        String recherche = texte.trim().toLowerCase(Locale.ROOT);
        for (Object tiers : tousLesTiersDisponibles) {
            if (obtenirNomTiers(tiers).toLowerCase(Locale.ROOT).equals(recherche)) {
                return tiers;
            }
        }
        for (Object tiers : tousLesTiersDisponibles) {
            if (obtenirNomTiers(tiers).toLowerCase(Locale.ROOT).contains(recherche)) {
                return tiers;
            }
        }
        return null;
    }

    @FXML
    private void gererClicEnregistrer() {
        Object tiersSelectionne = obtenirTiersSelectionne();

        if (tiersSelectionne == null) {
            afficherErreur("Veuillez sélectionner un " + (concerneUnClient ? "client" : "fournisseur") + " valide.");
            return;
        }

        boolean estOperationProduit = boutonTypeProduit.isSelected();

        if (!estOperationProduit && concerneUnClient && tiersSelectionne instanceof Client client && "Soldé".equals(client.getStatut())) {
            afficherErreur("Impossible d'enregistrer un paiement : client soldé.");
            return;
        }

        try {
            if (estOperationProduit) {
                enregistrerOperationProduit(tiersSelectionne);
            } else {
                enregistrerPaiement(tiersSelectionne);
            }
            fermerFenetre();
        } catch (SQLException erreurBaseDeDonnees) {
            erreurBaseDeDonnees.printStackTrace();
            afficherErreur("Impossible d'enregistrer l'opération dans la base de données.");
        } catch (NumberFormatException exceptionSaisieInvalide) {
            afficherErreur("Vérifiez la validité des montants et quantités saisis.");
        } catch (Exception e) {
            e.printStackTrace();
            afficherErreur("Une erreur s'est produite lors de l'enregistrement.");
        }
    }

    private void enregistrerOperationProduit(Object tiersSelectionne) throws SQLException {
        List<LigneProduit> lignesValides = new ArrayList<>();
        for (LigneFormulaireProduit ligne : lignesSaisies) {
            String nomProduit = ligne.champNomProduit.getText() == null ? "" : ligne.champNomProduit.getText().trim();
            if (nomProduit.isEmpty()) continue;

            String prixTxt = (ligne.champPrixUnitaire.getText() == null ? "0" : ligne.champPrixUnitaire.getText().trim()).replaceAll("\\s+", "");
            String qteTxt = (ligne.champQuantite.getText() == null ? "0" : ligne.champQuantite.getText().trim()).replaceAll("\\s+", "");

            BigDecimal prixUnitaire = new BigDecimal(prixTxt);
            int quantite = Integer.parseInt(qteTxt);
            if (prixUnitaire.signum() <= 0 || quantite <= 0) {
                throw new NumberFormatException("Ligne invalide");
            }
            lignesValides.add(new LigneProduit(nomProduit, prixUnitaire, quantite));
        }

        if (lignesValides.isEmpty()) {
            afficherErreur("Ajoutez au moins un produit avec un nom, un prix et une quantité valides.");
            return;
        }

        Utilisateur u = SessionUtilisateur.getUtilisateurConnecte();
        int idUtilisateurConnecte = (u != null) ? u.getIdUtilisateur() : 1;

        if (concerneUnClient) {
            if (!(tiersSelectionne instanceof Client)) {
                afficherErreur("Veuillez sélectionner un client valide.");
                return;
            }
            OperationClient operation = new OperationClient();
            operation.setIdClient(((Client) tiersSelectionne).getIdClient());
            operation.setDateOperation(LocalDateTime.now());
            operation.setIdUtilisateur(idUtilisateurConnecte);
            operation.setLignesProduits(lignesValides);
            operationClientDao.enregistrerOperationProduit(operation);
        } else {
            if (!(tiersSelectionne instanceof Fournisseur)) {
                afficherErreur("Veuillez sélectionner un fournisseur valide.");
                return;
            }
            OperationFournisseur operation = new OperationFournisseur();
            operation.setIdFournisseur(((Fournisseur) tiersSelectionne).getIdFournisseur());
            operation.setDateOperation(LocalDateTime.now());
            operation.setIdUtilisateur(idUtilisateurConnecte);
            operation.setLignesProduits(lignesValides);
            operationFournisseurDao.enregistrerOperationProduit(operation);
        }
    }

    private void enregistrerPaiement(Object tiersSelectionne) throws SQLException {
        String texteMontant = champMontantPaye.getText() == null ? "" : champMontantPaye.getText().trim();
        if (texteMontant.isEmpty()) {
            afficherErreur("Veuillez saisir le montant versé.");
            return;
        }
        String texteSansEspaces = texteMontant.replaceAll("\\s+", "");
        BigDecimal montantPaye = new BigDecimal(texteSansEspaces);
        if (montantPaye.signum() <= 0) {
            afficherErreur("Le montant versé doit être supérieur à zéro.");
            return;
        }

        BigDecimal resteActuel = BigDecimal.ZERO;
        if (tiersSelectionne instanceof Client client) resteActuel = client.getResteAPayer();
        else if (tiersSelectionne instanceof Fournisseur fournisseur) resteActuel = fournisseur.getResteAPayer();

        if (montantPaye.compareTo(resteActuel) > 0) {
            afficherErreur(PREFIXE_ERREUR_DEPASSEMENT + " ("
                    + FormatteurMontant.formaterMontantAvecDevise(resteActuel) + ").");
            return;
        }

        Utilisateur u = SessionUtilisateur.getUtilisateurConnecte();
        int idUtilisateurConnecte = (u != null) ? u.getIdUtilisateur() : 1;
        String modePaiement = listeDeroulanteModePaiement.getSelectionModel().getSelectedItem();
        if (modePaiement == null) modePaiement = "Espèces";

        if (concerneUnClient) {
            if (!(tiersSelectionne instanceof Client)) {
                afficherErreur("Veuillez sélectionner un client valide.");
                return;
            }
            OperationClient operation = new OperationClient();
            operation.setIdClient(((Client) tiersSelectionne).getIdClient());
            operation.setDateOperation(LocalDateTime.now());
            operation.setIdUtilisateur(idUtilisateurConnecte);
            operation.setMontantPaye(montantPaye);
            operation.setModePaiement(modePaiement);
            operationClientDao.enregistrerPaiement(operation);
        } else {
            if (!(tiersSelectionne instanceof Fournisseur)) {
                afficherErreur("Veuillez sélectionner un fournisseur valide.");
                return;
            }
            OperationFournisseur operation = new OperationFournisseur();
            operation.setIdFournisseur(((Fournisseur) tiersSelectionne).getIdFournisseur());
            operation.setDateOperation(LocalDateTime.now());
            operation.setIdUtilisateur(idUtilisateurConnecte);
            operation.setMontantPaye(montantPaye);
            operation.setModePaiement(modePaiement);
            operationFournisseurDao.enregistrerPaiement(operation);
        }
    }

    @FXML
    private void gererClicAnnuler() {
        fermerFenetre();
    }

    private void afficherErreur(String message) {
        libelleErreurFormulaire.setText(message);
        libelleErreurFormulaire.setVisible(true);
        libelleErreurFormulaire.setManaged(true);
    }

    private void fermerFenetre() {
        ((javafx.stage.Stage) listeDeroulanteTiers.getScene().getWindow()).close();
    }
}
