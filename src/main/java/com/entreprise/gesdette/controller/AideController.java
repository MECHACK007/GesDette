package com.entreprise.gesdette.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Écran "Aide &amp; Support" : coordonnées de l'éditeur (MET-tech) pour
 * contacter le support en cas de question ou de bug sur GesDette.
 */
public class AideController {

    @FXML private Label libelleEmailSupport;
    @FXML private Label libelleTelephoneSupport;
    @FXML private Label libelleSiteWebSupport;

    @FXML
    private void initialize() {
        libelleEmailSupport.setText("mettech782@gmail.com");
        libelleTelephoneSupport.setText("06 694 19 47");
        libelleSiteWebSupport.setText("https://site-vitrine-mettech-seven.vercel.app");
    }
}
