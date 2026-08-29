package com.entreprise.gesdette.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Point d'accès unique à la connexion MySQL.
 * Les paramètres réseau (IP, port, identifiants) sont lus depuis
 * config.properties pour éviter de reconstruire l'application
 * quand l'adresse IP du serveur change (voir cahier des charges §11.5).
 */
public class DatabaseConnection {

    private static final String NOM_FICHIER_CONFIG = "config.properties";
    private static final String CHEMIN_FICHIER_CONFIG_EMBARQUE = "/config.properties";

    private static String urlConnexion;
    private static String utilisateurBase;
    private static String motDePasseBase;

    static {
        chargerConfiguration();
    }

    private static void chargerConfiguration() {
        Properties proprietes = new Properties();

        // Un config.properties externe, à côté de l'exécutable (installateur),
        // permet à chaque site de pointer vers son propre serveur MySQL sans
        // reconstruire l'application. À défaut, on retombe sur celui embarqué
        // dans le jar (utile en développement, via mvn javafx:run).
        File fichierExterne = new File(NOM_FICHIER_CONFIG);
        if (fichierExterne.isFile()) {
            try (InputStream fluxConfig = new FileInputStream(fichierExterne)) {
                proprietes.load(fluxConfig);
            } catch (IOException exceptionLecture) {
                System.err.println("Impossible de lire " + fichierExterne.getAbsolutePath() + " : " + exceptionLecture.getMessage());
            }
        } else {
            try (InputStream fluxConfig = DatabaseConnection.class.getResourceAsStream(CHEMIN_FICHIER_CONFIG_EMBARQUE)) {
                if (fluxConfig != null) {
                    proprietes.load(fluxConfig);
                }
            } catch (IOException exceptionLecture) {
                System.err.println("Impossible de lire config.properties, utilisation des valeurs par défaut.");
            }
        }

        String adresseIpServeur = proprietes.getProperty("db.host", "localhost");
        String portServeur = proprietes.getProperty("db.port", "3306");
        String nomBaseDeDonnees = proprietes.getProperty("db.name", "gesdette");

        urlConnexion = "jdbc:mysql://" + adresseIpServeur + ":" + portServeur + "/" + nomBaseDeDonnees
                + "?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
        utilisateurBase = proprietes.getProperty("db.user", "root");
        motDePasseBase = proprietes.getProperty("db.password", "");
    }

    public static Connection obtenirConnexion() throws SQLException {
        return DriverManager.getConnection(urlConnexion, utilisateurBase, motDePasseBase);
    }
}
