-- =========================================================
-- GesDette — Script de création de la base de données
-- MySQL 8, moteur InnoDB
-- =========================================================

CREATE DATABASE IF NOT EXISTS gesdette CHARACTER SET utf8mb4;
USE gesdette;

-- ---------------------------------------------------------
-- Table : utilisateurs
-- ---------------------------------------------------------
CREATE TABLE utilisateurs (
  idUtilisateur          INT AUTO_INCREMENT PRIMARY KEY,
  nom                    VARCHAR(100) NOT NULL,
  prenom                 VARCHAR(100) NOT NULL,
  login                  VARCHAR(50)  NOT NULL UNIQUE,
  motDePasse             VARCHAR(255) NOT NULL,
  role                   ENUM('ADMIN','STANDARD') NOT NULL DEFAULT 'STANDARD',
  motDePasseTemporaire   BOOLEAN NOT NULL DEFAULT FALSE,
  actif                  BOOLEAN NOT NULL DEFAULT TRUE,
  dateCreation           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- Table : clients
-- ---------------------------------------------------------
CREATE TABLE clients (
  idClient       INT AUTO_INCREMENT PRIMARY KEY,
  nomComplet     VARCHAR(150) NOT NULL,
  telephone      VARCHAR(30)  NOT NULL,
  adresse        VARCHAR(255),
  email          VARCHAR(150),
  dateCreation   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- Table : fournisseurs
-- ---------------------------------------------------------
CREATE TABLE fournisseurs (
  idFournisseur  INT AUTO_INCREMENT PRIMARY KEY,
  nomComplet     VARCHAR(150) NOT NULL,
  telephone      VARCHAR(30)  NOT NULL,
  adresse        VARCHAR(255),
  email          VARCHAR(150),
  dateCreation   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- Table : operationsClient (en-tête d'opération — 1 visite)
-- ---------------------------------------------------------
CREATE TABLE operationsClient (
  idOperation      INT AUTO_INCREMENT PRIMARY KEY,
  idClient         INT NOT NULL,
  typeOperation    ENUM('PRODUIT','PAIEMENT') NOT NULL,
  dateOperation    DATETIME NOT NULL,
  montantPaye      DECIMAL(14,2) NULL,
  modePaiement     VARCHAR(50)   NULL,
  idUtilisateur    INT NOT NULL,
  FOREIGN KEY (idClient) REFERENCES clients(idClient) ON DELETE CASCADE,
  FOREIGN KEY (idUtilisateur) REFERENCES utilisateurs(idUtilisateur)
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- Table : lignesOperationClient (produits d'une opération)
-- ---------------------------------------------------------
CREATE TABLE lignesOperationClient (
  idLigne         INT AUTO_INCREMENT PRIMARY KEY,
  idOperation     INT NOT NULL,
  nomProduit      VARCHAR(150) NOT NULL,
  prixUnitaire    DECIMAL(12,2) NOT NULL,
  quantite        INT NOT NULL,
  montantLigne    DECIMAL(14,2) NOT NULL,
  FOREIGN KEY (idOperation) REFERENCES operationsClient(idOperation) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- Table : operationsFournisseur (en-tête d'opération)
-- ---------------------------------------------------------
CREATE TABLE operationsFournisseur (
  idOperation      INT AUTO_INCREMENT PRIMARY KEY,
  idFournisseur    INT NOT NULL,
  typeOperation    ENUM('PRODUIT','PAIEMENT') NOT NULL,
  dateOperation    DATETIME NOT NULL,
  montantPaye      DECIMAL(14,2) NULL,
  modePaiement     VARCHAR(50)   NULL,
  idUtilisateur    INT NOT NULL,
  FOREIGN KEY (idFournisseur) REFERENCES fournisseurs(idFournisseur) ON DELETE CASCADE,
  FOREIGN KEY (idUtilisateur) REFERENCES utilisateurs(idUtilisateur)
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- Table : lignesOperationFournisseur
-- ---------------------------------------------------------
CREATE TABLE lignesOperationFournisseur (
  idLigne         INT AUTO_INCREMENT PRIMARY KEY,
  idOperation     INT NOT NULL,
  nomProduit      VARCHAR(150) NOT NULL,
  prixUnitaire    DECIMAL(12,2) NOT NULL,
  quantite        INT NOT NULL,
  montantLigne    DECIMAL(14,2) NOT NULL,
  FOREIGN KEY (idOperation) REFERENCES operationsFournisseur(idOperation) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- Table : parametresApplication (ligne unique, écran Paramètres)
-- ---------------------------------------------------------
CREATE TABLE parametresApplication (
  id             INT PRIMARY KEY DEFAULT 1,
  nomEntreprise  VARCHAR(150) NOT NULL DEFAULT 'GesDette Enterprise',
  devise         VARCHAR(20)  NOT NULL DEFAULT 'FCFA',
  CONSTRAINT chk_parametresApplication_singleton CHECK (id = 1)
) ENGINE=InnoDB;

INSERT INTO parametresApplication (id, nomEntreprise, devise) VALUES (1, 'GesDette Enterprise', 'FCFA');

-- ---------------------------------------------------------
-- Index utiles pour les calculs de totaux et tris par date
-- ---------------------------------------------------------
CREATE INDEX idx_operationsClient_client ON operationsClient(idClient, dateOperation);
CREATE INDEX idx_operationsFournisseur_fournisseur ON operationsFournisseur(idFournisseur, dateOperation);

-- ---------------------------------------------------------
-- Compte administrateur initial
-- Mot de passe par défaut : Admin@2026 (haché en BCrypt)
-- À changer obligatoirement à la première connexion.
-- ---------------------------------------------------------
INSERT INTO utilisateurs (nom, prenom, login, motDePasse, role, motDePasseTemporaire)
VALUES ('Admin', 'Système', 'admin', '$2a$12$LQSu8aAob154GETmQARUp.GpPOyZ3Xh/hNhKE0E6z0zUINbcYz.Ci', 'ADMIN', TRUE);
