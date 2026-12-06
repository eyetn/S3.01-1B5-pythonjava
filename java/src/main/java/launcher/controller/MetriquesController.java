package launcher.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import launcher.model.Metriques;

/**
 * Contrôleur de l'onglet de visualisation des métriques générales
 */
public class MetriquesController {

    // Composants récupérés depuis le fichier FXML
    @FXML
    private BorderPane racine;
    @FXML
    private Label lblEtat;

    @FXML
    private BarChart<String, Number> grapheTemps;
    @FXML
    private BarChart<String, Number> grapheEnergie;
    @FXML
    private BarChart<String, Number> grapheTaux;

    /**
     * Appelée automatiquement au chargement du FXML.
     */
    @FXML
    public void initialize() {

        // Désactivation des animations lors des actualisations (évitement de bug si actualisations répétées)
        grapheTemps.setAnimated(false);
        grapheEnergie.setAnimated(false);
        grapheTaux.setAnimated(false);

        // Noms des axes verticaux
        grapheTemps.getYAxis().setLabel("Unités de temps");
        grapheEnergie.getYAxis().setLabel("Énergie");
        grapheTaux.getYAxis().setLabel("Pourcentage (%)");
    }

    /**
     * Récupère le chemin du fichier de métriques depuis le fichier de
     * configuration de Python.
     * @return Le chemin du ficher de métriques
     */
    private Path recupererCheminMetriques() throws IOException {

        Path config = Path.of("python/ressources/config.txt");

        // Parcourir les lignes du fichier de configuration
        for (String ligne : Files.readAllLines(config)) {

            String[] parties = ligne.split("=", 2);

            if (parties.length == 2) {

                String cle = parties[0].trim();
                String valeur = parties[1].trim();

                if (cle.equals("fichier_metriques")) {

                    // Vérifier que le chemin a été renseigné
                    if (valeur.isEmpty()) {
                        throw new IOException("Chemin non renseigné");
                    }

                    // Convertir le texte en chemin absolu
                    return Path.of(valeur).toAbsolutePath().normalize();
                }
            }
        }

        throw new IOException("fichier_metriques absent de la configuration");
    }

    /**
     * Lit le fichier CSV contenant les métriques. Chaque ligne est convertie en
     * un objet Metriques.
     *
     * @param chemin : chemin du fichier csv contenant les métriques
     * @return Liste de Metriques (cf. model/Metriques.java)
     */
    private List<Metriques> lireMetriques(Path chemin) throws IOException {

        List<Metriques> liste = new ArrayList<>();

        // Le fichier sera automatiquement fermé à la fin du try
        try (BufferedReader lecteur = Files.newBufferedReader(chemin)) {

            // Ignorer la première ligne contenant les noms des colonnes
            lecteur.readLine();

            String ligne;

            // Lire toutes les lignes du fichier
            while ((ligne = lecteur.readLine()) != null) {

                if (ligne.isBlank()) {
                    continue;
                }

                // Séparer les valeurs du CSV
                String[] valeurs = ligne.split(",", -1);

                if (valeurs.length != 8) {
                    throw new IOException("Ligne CSV invalide : " + ligne);
                }

                // Construire un objet à partir des valeurs lues
                Metriques m = new Metriques(
                        Integer.parseInt(valeurs[0]),
                        valeurs[1],
                        Double.parseDouble(valeurs[2]),
                        Double.parseDouble(valeurs[3]),
                        Integer.parseInt(valeurs[4]),
                        Double.parseDouble(valeurs[5]),
                        Double.parseDouble(valeurs[6]),
                        Double.parseDouble(valeurs[7])
                );

                liste.add(m);
            }
        }

        return liste;
    }

    /**
     * Affiche les trois métriques temporelles.
     * Une série correspond à une couleur dans le graphique.
     * @param liste : Liste de Metriques (cf. model/Metriques.java)
     */
    private void afficherTemps(List<Metriques> liste) {

        // Supprimer les anciennes données du graphique
        grapheTemps.getData().clear();

        // Créer une série par métrique
        XYChart.Series<String, Number> attente = new XYChart.Series<>();
        attente.setName("Temps d'attente moyen");

        XYChart.Series<String, Number> reponse = new XYChart.Series<>();
        reponse.setName("Temps de réponse moyen");

        XYChart.Series<String, Number> makespan = new XYChart.Series<>();
        makespan.setName("Makespan");

        // Ajouter les valeurs de chaque algorithme
        for (Metriques m : liste) {

            String algo = m.algorithme();
            attente.getData().add(new XYChart.Data<>(algo, m.tempsAttente()));

            reponse.getData().add(new XYChart.Data<>(algo, m.tempsReponse()));

            makespan.getData().add(new XYChart.Data<>(algo, m.makespan()));
        }

        // Ajouter les séries au graphique
        grapheTemps.getData().add(attente);
        grapheTemps.getData().add(reponse);
        grapheTemps.getData().add(makespan);
    }

    /**
     * Compare l'énergie consommée et disponible pour chaque algorithme.
     * @param liste : Liste de Metriques (cf. model/Metriques.java)
     */
    private void afficherEnergie(List<Metriques> liste) {

        grapheEnergie.getData().clear();

        XYChart.Series<String, Number> consommee
                = new XYChart.Series<>();
        consommee.setName("Énergie consommée");

        XYChart.Series<String, Number> disponible
                = new XYChart.Series<>();
        disponible.setName("Énergie disponible");

        for (Metriques m : liste) {

            consommee.getData().add(
                    new XYChart.Data<>(
                            m.algorithme(), m.energieConsommee()
                    )
            );

            disponible.getData().add(
                    new XYChart.Data<>(
                            m.algorithme(), m.energieDisponible()
                    )
            );
        }

        grapheEnergie.getData().add(consommee);
        grapheEnergie.getData().add(disponible);
    }

    /**
     * Affiche le pourcentage d'utilisation énergétique.
     * @param liste : Liste de Metriques (cf. model/Metriques.java)
     */
    private void afficherTaux(List<Metriques> liste) {

        grapheTaux.getData().clear();

        XYChart.Series<String, Number> taux
                = new XYChart.Series<>();
        taux.setName("Taux d'utilisation");

        for (Metriques m : liste) {

            // Python fournit un ratio : 0.386 devient 38.6 %
            taux.getData().add(
                    new XYChart.Data<>(
                            m.algorithme(), m.tauxUtilisation() * 100
                    )
            );
        }

        grapheTaux.getData().add(taux);
    }

    /**
     * Charge/recharge les résultats et actualise les trois graphiques.
     */
    @FXML
    public void actualiser() {

        try {
            // Chemin provisoire pour tester les graphiques
            Path chemin = recupererCheminMetriques();

            // recup vrai chemin
            // Récupérer les données
            List<Metriques> liste = lireMetriques(chemin);

            // Actualiser les trois graphiques
            afficherTemps(liste);
            afficherEnergie(liste);
            afficherTaux(liste);

            lblEtat.setText("Résultats chargés.");

        } catch (IOException | NumberFormatException e) {

            // Afficher l'erreur sans fermer l'application
            lblEtat.setText("Erreur de lecture des métriques");

            // Afficher les détails dans la console
            e.printStackTrace();
        }
    }
}
