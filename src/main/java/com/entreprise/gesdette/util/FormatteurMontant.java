package com.entreprise.gesdette.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Centralise le formatage des montants (FCFA, séparateur d'espace)
 * et des dates affichées dans toute l'application.
 */
public class FormatteurMontant {

    private static final DecimalFormat FORMAT_MONTANT = creerFormatMontant();
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRENCH);
    private static final DateTimeFormatter FORMAT_DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.FRENCH);

    // Devise configurable depuis l'écran Paramètres (table parametresApplication),
    // chargée au démarrage par MainLayoutController. "FCFA" tant que rien n'a été chargé.
    private static volatile String devise = "FCFA";

    private FormatteurMontant() {
    }

    public static void definirDevise(String nouvelleDevise) {
        if (nouvelleDevise != null && !nouvelleDevise.isBlank()) {
            devise = nouvelleDevise.trim();
        }
    }

    private static DecimalFormat creerFormatMontant() {
        DecimalFormatSymbols symboles = new DecimalFormatSymbols(Locale.FRENCH);
        symboles.setGroupingSeparator(' ');
        DecimalFormat format = new DecimalFormat("#,##0", symboles);
        return format;
    }

    public static String formaterMontant(BigDecimal montant) {
        if (montant == null) {
            return "0";
        }
        return FORMAT_MONTANT.format(montant);
    }

    public static String formaterMontantAvecDevise(BigDecimal montant) {
        return formaterMontant(montant) + " " + devise;
    }

    public static String formaterDate(LocalDateTime date) {
        return date == null ? "—" : date.format(FORMAT_DATE);
    }

    public static String formaterDateHeure(LocalDateTime date) {
        return date == null ? "—" : date.format(FORMAT_DATE_HEURE);
    }
}
