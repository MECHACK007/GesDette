package com.entreprise.gesdette;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class Main extends Application {

    private static Stage fenetrePrincipale;

    public static Stage getFenetrePrincipale() {
        return fenetrePrincipale;
    }

    @Override
    public void start(Stage stage) throws IOException {
        fenetrePrincipale = stage;
        stage.setTitle("GesDette");
        stage.getIcons().add(new javafx.scene.image.Image(
                getClass().getResourceAsStream("/images/icon.png")));

        afficherEcranConnexion();
        stage.show();
    }

    public static void afficherEcranConnexion() throws IOException {
        changerScene("/fxml/connexion.fxml", 400, 460);
    }

    public static void afficherEcranChangementMotDePasse() throws IOException {
        changerScene("/fxml/changementMotDePasse.fxml", 480, 560);
    }

    public static void afficherApplicationPrincipale() throws IOException {
        changerScene("/fxml/mainLayout.fxml", 1280, 800);
        // En différé (runLater), séparé des setWidth/setHeight/centerOnScreen
        // ci-dessous : les appliquer dans le même passage que setMaximized(true)
        // fait perdre l'état maximisé sur Windows (la fenêtre repasse en mode
        // restauré à la taille indiquée au lieu de rester plein écran).
        Platform.runLater(() -> fenetrePrincipale.setMaximized(true));
    }

    private static void changerScene(String cheminFxml, double largeur, double hauteur) throws IOException {
        FXMLLoader chargeurFxml = new FXMLLoader(Main.class.getResource(cheminFxml));
        Parent racine = chargeurFxml.load();
        Scene scene = new Scene(racine, largeur, hauteur);
        scene.getStylesheets().add(Main.class.getResource("/css/style.css").toExternalForm());
        fenetrePrincipale.setScene(scene);
        fenetrePrincipale.setWidth(largeur);
        fenetrePrincipale.setHeight(hauteur);
        fenetrePrincipale.centerOnScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
