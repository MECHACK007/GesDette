# GesDette

Application desktop de gestion des dettes clients et fournisseurs.
Java 21 · JavaFX · Maven · MySQL.

## Démarrage rapide

1. Créer la base de données : exécuter `database/gesdette.sql` dans MySQL
   (crée le schéma et un compte administrateur initial).
2. Compte admin initial : `admin` / `Admin@2026` (mot de passe temporaire,
   à changer à la première connexion).
3. Adapter `src/main/resources/config.properties` avec l'adresse IP du
   poste hébergeant MySQL (voir cahier des charges §7.2).
4. Lancer l'application :
   ```
   mvn clean javafx:run
   ```

## Structure du projet

Voir le cahier des charges (§8) pour le détail de l'arborescence. En résumé :

- `model/` — classes métier (Client, Fournisseur, OperationClient, OperationFournisseur, LigneProduit, Utilisateur)
- `dao/` — accès aux données (une classe par entité, aucune requête SQL ailleurs)
- `controller/` — un contrôleur par écran FXML
- `util/` — connexion base de données, session, sécurité, formatage, ouverture des modales
- `resources/fxml/` — les écrans
- `resources/css/style.css` — la charte graphique (bleu/blanc)

## Ce qui est implémenté

- Connexion, mot de passe oublié (redirection admin), changement de mot de passe obligatoire
- Tableau de bord (KPI, position nette, activité récente)
- Clients et Fournisseurs : liste, recherche, ajout, modification, suppression
- Ajout d'opération avec panier multi-produits (plusieurs lignes) ou paiement
- Détail client/fournisseur avec historique groupé par opération et détail dépliable pour les opérations à plusieurs produits
- Gestion des utilisateurs (admin) : création de compte, réinitialisation de mot de passe

## Prochaines étapes suggérées

- Génération du setup avec `jpackage` (voir cahier des charges §11 et le guide VS Code fourni séparément)
- Export PDF des états de dette (iText/JasperReports, non implémenté ici)
- Journalisation (logs) des actions sensibles
