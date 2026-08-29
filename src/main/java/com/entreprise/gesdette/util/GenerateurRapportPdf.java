package com.entreprise.gesdette.util;

import com.entreprise.gesdette.model.Client;
import com.entreprise.gesdette.model.Fournisseur;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Génère les rapports PDF de situation financière des clients et fournisseurs
 * (mêmes totaux que les listes affichées à l'écran, calculés via les DAO).
 */
public class GenerateurRapportPdf {

    private static final Font POLICE_TITRE = new Font(Font.HELVETICA, 18, Font.BOLD, new Color(15, 23, 42));
    private static final Font POLICE_SOUS_TITRE = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.GRAY);
    private static final Font POLICE_ENTETE = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
    private static final Font POLICE_CELLULE = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.BLACK);
    private static final Color COULEUR_ENTETE = new Color(37, 99, 235);

    private static final String[] ENTETES = {
            "Nom", "Dernière opération", "Dette totale", "Versé", "Reste à payer", "Statut"
    };
    private static final float[] LARGEURS_COLONNES = {26f, 16f, 15f, 15f, 15f, 13f};

    private GenerateurRapportPdf() {
    }

    public static void genererRapportClients(List<Client> clients, File destination) throws Exception {
        Document document = creerDocumentAvecEntete("Rapport des clients", destination);
        PdfPTable tableau = creerTableau();

        for (Client client : clients) {
            ajouterLigne(tableau,
                    client.getNomComplet(),
                    FormatteurMontant.formaterDate(client.getDateDerniereOperation()),
                    FormatteurMontant.formaterMontantAvecDevise(client.getMontantTotalDette()),
                    FormatteurMontant.formaterMontantAvecDevise(client.getMontantTotalVerse()),
                    FormatteurMontant.formaterMontantAvecDevise(client.getResteAPayer()),
                    client.getStatut());
        }

        document.add(tableau);
        document.close();
    }

    public static void genererRapportFournisseurs(List<Fournisseur> fournisseurs, File destination) throws Exception {
        Document document = creerDocumentAvecEntete("Rapport des fournisseurs", destination);
        PdfPTable tableau = creerTableau();

        for (Fournisseur fournisseur : fournisseurs) {
            ajouterLigne(tableau,
                    fournisseur.getNomComplet(),
                    FormatteurMontant.formaterDate(fournisseur.getDateDerniereOperation()),
                    FormatteurMontant.formaterMontantAvecDevise(fournisseur.getMontantTotalDette()),
                    FormatteurMontant.formaterMontantAvecDevise(fournisseur.getMontantTotalVerse()),
                    FormatteurMontant.formaterMontantAvecDevise(fournisseur.getResteAPayer()),
                    fournisseur.getStatut());
        }

        document.add(tableau);
        document.close();
    }

    private static Document creerDocumentAvecEntete(String titre, File destination) throws DocumentException, java.io.IOException {
        Document document = new Document(PageSize.A4.rotate(), 30, 30, 30, 30);
        PdfWriter.getInstance(document, new FileOutputStream(destination));
        document.open();

        Paragraph paragrapheTitre = new Paragraph(titre, POLICE_TITRE);
        paragrapheTitre.setSpacingAfter(4);
        document.add(paragrapheTitre);

        Paragraph paragrapheDate = new Paragraph(
                "Généré le " + FormatteurMontant.formaterDateHeure(LocalDateTime.now()), POLICE_SOUS_TITRE);
        paragrapheDate.setSpacingAfter(16);
        document.add(paragrapheDate);

        return document;
    }

    private static PdfPTable creerTableau() throws DocumentException {
        PdfPTable tableau = new PdfPTable(ENTETES.length);
        tableau.setWidthPercentage(100);
        tableau.setWidths(LARGEURS_COLONNES);

        for (String entete : ENTETES) {
            PdfPCell cellule = new PdfPCell(new Phrase(entete, POLICE_ENTETE));
            cellule.setBackgroundColor(COULEUR_ENTETE);
            cellule.setPadding(6);
            tableau.addCell(cellule);
        }
        tableau.setHeaderRows(1);
        return tableau;
    }

    private static void ajouterLigne(PdfPTable tableau, String... valeurs) {
        for (String valeur : valeurs) {
            PdfPCell cellule = new PdfPCell(new Phrase(valeur == null ? "" : valeur, POLICE_CELLULE));
            cellule.setPadding(5);
            tableau.addCell(cellule);
        }
    }
}
