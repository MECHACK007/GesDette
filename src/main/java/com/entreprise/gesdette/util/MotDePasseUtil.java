package com.entreprise.gesdette.util;

import org.mindrot.jbcrypt.BCrypt;

import java.security.SecureRandom;

/**
 * Utilitaires de sécurité liés aux mots de passe :
 * hachage BCrypt, vérification, et génération de mots de passe
 * temporaires lors d'une réinitialisation par l'administrateur.
 */
public class MotDePasseUtil {

    private static final String CARACTERES_AUTORISES = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final int LONGUEUR_MOT_DE_PASSE_TEMPORAIRE = 10;
    private static final SecureRandom generateurAleatoire = new SecureRandom();

    public static final int LONGUEUR_MINIMALE_MOT_DE_PASSE = 8;
    private static final String CARACTERES_SPECIAUX = "!@#$%^&*()_+-=[]{}|;:,.<>?/~`\"'\\";

    private MotDePasseUtil() {
    }

    /**
     * Vérifie la politique de sécurité des mots de passe choisis par les
     * utilisateurs (au moins 8 caractères, majuscule, minuscule, chiffre et
     * caractère spécial). Retourne le premier critère manquant sous forme de
     * message prêt à afficher, ou {@code null} si le mot de passe est valide.
     */
    public static String validerComplexite(String motDePasse) {
        if (motDePasse == null || motDePasse.length() < LONGUEUR_MINIMALE_MOT_DE_PASSE) {
            return "Le mot de passe doit contenir au moins " + LONGUEUR_MINIMALE_MOT_DE_PASSE + " caractères.";
        }
        if (motDePasse.chars().noneMatch(Character::isUpperCase)) {
            return "Le mot de passe doit contenir au moins une lettre majuscule.";
        }
        if (motDePasse.chars().noneMatch(Character::isLowerCase)) {
            return "Le mot de passe doit contenir au moins une lettre minuscule.";
        }
        if (motDePasse.chars().noneMatch(Character::isDigit)) {
            return "Le mot de passe doit contenir au moins un chiffre.";
        }
        if (motDePasse.chars().noneMatch(caractere -> CARACTERES_SPECIAUX.indexOf(caractere) >= 0)) {
            return "Le mot de passe doit contenir au moins un caractère spécial (ex: ! @ # $ % -).";
        }
        return null;
    }

    public static String hacher(String motDePasseEnClair) {
        return BCrypt.hashpw(motDePasseEnClair, BCrypt.gensalt(12));
    }

    public static boolean verifier(String motDePasseEnClair, String motDePasseHache) {
        if (motDePasseEnClair == null || motDePasseHache == null) return false;
        try {
            return BCrypt.checkpw(motDePasseEnClair, motDePasseHache);
        } catch (IllegalArgumentException hachageInvalide) {
            // Le hash stocké n'est pas un hash BCrypt valide : on refuse
            // l'accès plutôt que de retomber sur une comparaison en clair.
            return false;
        }
    }

    /**
     * Génère un mot de passe temporaire lisible (sans caractères ambigus
     * comme 0/O ou 1/l), affiché par l'administrateur à l'utilisateur
     * lors d'une réinitialisation (cahier des charges §4.1).
     */
    public static String genererMotDePasseTemporaire() {
        StringBuilder motDePasseGenere = new StringBuilder(LONGUEUR_MOT_DE_PASSE_TEMPORAIRE);
        for (int position = 0; position < LONGUEUR_MOT_DE_PASSE_TEMPORAIRE; position++) {
            int indexCaractere = generateurAleatoire.nextInt(CARACTERES_AUTORISES.length());
            motDePasseGenere.append(CARACTERES_AUTORISES.charAt(indexCaractere));
        }
        return motDePasseGenere.toString();
    }
}
