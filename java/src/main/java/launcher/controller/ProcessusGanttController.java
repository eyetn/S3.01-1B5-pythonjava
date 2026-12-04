package launcher.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;

/**
 * Contrôleur de l'onglet de visualisation des processus.
 *
 * Charge les fichiers de résultats configurés au démarrage et à chaque clic sur
 * « Actualiser », permet de choisir l'algorithme et les processus à afficher,
 * puis transmet la sélection à {@link VueGanttProcessus}
 * @author Anthony
 */
public class ProcessusGanttController {

    private static final Path CONFIG_FILE = Path.of("python", "ressources", "config.txt");
    /** Algorithmes dont les clés de configuration se terminent par ce nom. */
    private static final List<String> ALGORITHMES = List.of("FIFO", "RoundRobin", "Priorite", "EDF");

    @FXML
    private ChoiceBox<String> choixAlgorithme;
    @FXML
    private FlowPane choixProcessus;
    @FXML
    private Button btnSelectionnerTous;
    @FXML
    private Button btnDeselectionnerTous;
    @FXML
    private Label messageEtat;
    @FXML
    private StackPane conteneurGantt;

    private final Map<String, ResultFiles> resultats = new LinkedHashMap<>();
    private VueGanttProcessus vueGantt;
    /** Vrai pendant qu'on modifie le ChoiceBox par code (évite de recharger deux fois). */
    private boolean actualisation;

    /** Initialise la vue et charge les derniers résultats déjà disponibles. */
    @FXML
    private void initialize() {
        vueGantt = new VueGanttProcessus(conteneurGantt);
        activerBoutons(false);
        chargerResultats();
    }

    /** Recharge les résultats depuis les fichiers (bouton « Actualiser »). */
    @FXML
    private void actionActualiser() {
        chargerResultats();
    }

    /** Recherche les fichiers de résultats configurés et remplit les contrôles de l'onglet. */
    private void chargerResultats() {
        resultats.clear();
        choixAlgorithme.getItems().clear();
        try {
            Map<String, String> configuration = lireConfiguration();
            Path processus = fichier(configuration, "fichier_processus");
            for (String algorithme : ALGORITHMES) {
                Path global = fichier(configuration, "fichier_global_" + algorithme);
                Path allocations = fichier(configuration, "fichier_allocations_" + algorithme);
                if (processus != null && global != null && allocations != null) {
                    resultats.put(algorithme, new ResultFiles(global, allocations, processus));
                }
            }
        } catch (IOException e) {
            aucunResultat("Impossible de lire la configuration des résultats : " + e.getMessage());
            return;
        }
        if (resultats.isEmpty()) {
            aucunResultat("Aucun résultat pour le moment : lancez un algorithme puis cliquez sur Actualiser.");
            return;
        }

        actualisation = true;
        try {
            choixAlgorithme.getItems().setAll(resultats.keySet());
            choixAlgorithme.getSelectionModel().selectFirst();
        } finally {
            actualisation = false;
        }
        afficherResultatsChoisis();
    }

    /** Affiche les résultats associés à l'algorithme sélectionné. */
    @FXML
    private void actionChoisirAlgorithme() {
        if (!actualisation) {
            afficherResultatsChoisis();
        }
    }

    /** Coche tous les processus disponibles. */
    @FXML
    private void actionSelectionnerTous() {
        modifierSelection(true);
    }

    /** Décoche tous les processus disponibles. */
    @FXML
    private void actionDeselectionnerTous() {
        modifierSelection(false);
    }

    /** Charge les intervalles de l'algorithme sélectionné et met à jour le Gantt. */
    private void afficherResultatsChoisis() {
        String algorithme = choixAlgorithme.getValue();
        ResultFiles fichiers = resultats.get(algorithme);
        if (fichiers == null) {
            return;
        }
        try {
            List<String> ids = vueGantt.load(fichiers.global(), fichiers.allocations(), fichiers.processus());
            choixProcessus.getChildren().setAll(ids.stream().map(id -> {
                CheckBox choix = new CheckBox(id);
                choix.setSelected(true);
                choix.setOnAction(event -> afficherSelection());
                return choix;
            }).toList());
            activerBoutons(!ids.isEmpty());
            messageEtat.setText(ids.isEmpty()
                    ? "Aucun processus n'a été exécuté pour cet algorithme."
                    : "Résultats chargés pour " + algorithme + ".");
            afficherSelection();
        } catch (IOException e) {
            aucunResultat("Impossible de lire les résultats : " + e.getMessage());
        }
    }

    /**
     * Coche ou décoche toutes les cases, puis rafraîchit le Gantt une seule fois
     * ({@code setSelected} ne déclenche pas l'action des cases).
     *
     * @param selected {@code true} pour tout cocher, {@code false} pour tout décocher
     */
    private void modifierSelection(boolean selected) {
        choixProcessus.getChildren().forEach(node -> ((CheckBox) node).setSelected(selected));
        afficherSelection();
    }

    /** Transmet à la vue Gantt l'ensemble des processus actuellement cochés. */
    private void afficherSelection() {
        vueGantt.show(choixProcessus.getChildren().stream()
                .map(node -> (CheckBox) node)
                .filter(CheckBox::isSelected)
                .map(CheckBox::getText)
                .collect(Collectors.toCollection(LinkedHashSet::new)));
    }

    /**
     * Active ou désactive les boutons « Tout » et « Aucun ».
     *
     * @param actifs {@code true} pour les activer
     */
    private void activerBoutons(boolean actifs) {
        btnSelectionnerTous.setDisable(!actifs);
        btnDeselectionnerTous.setDisable(!actifs);
    }

    /**
     * Affiche un message d'état, vide la liste des processus et le Gantt.
     *
     * @param message texte à afficher
     */
    private void aucunResultat(String message) {
        messageEtat.setText(message);
        choixProcessus.getChildren().clear();
        activerBoutons(false);
        vueGantt.show(Set.of());
    }

    /**
     * Lit les lignes {@code clé=valeur} du fichier de configuration (les lignes {@code #} sont ignorées).
     *
     * @return configuration indexée par nom de clé
     * @throws IOException si le fichier est absent ou illisible
     */
    private static Map<String, String> lireConfiguration() throws IOException {
        Map<String, String> configuration = new LinkedHashMap<>();
        for (String ligne : Files.readAllLines(CONFIG_FILE, StandardCharsets.UTF_8)) {
            String texte = ligne.trim();
            int separateur = texte.indexOf('=');
            if (separateur > 0 && texte.charAt(0) != '#') {
                configuration.put(texte.substring(0, separateur).trim(), texte.substring(separateur + 1).trim());
            }
        }
        return configuration;
    }

    /**
     * Résout le fichier désigné par une clé de configuration.
     *
     * @param configuration configuration contenant la clé
     * @param cle clé du chemin à résoudre
     * @return chemin absolu normalisé, ou {@code null} si la clé est absente, invalide ou si le fichier n'existe pas
     */
    private static Path fichier(Map<String, String> configuration, String cle) {
        String valeur = configuration.getOrDefault(cle, "");
        try {
            Path chemin = valeur.isBlank() ? null : Path.of(valeur).toAbsolutePath().normalize();
            return chemin != null && Files.isRegularFile(chemin) ? chemin : null;
        } catch (InvalidPathException e) {
            return null;
        }
    }

    /**
     * Regroupe les trois fichiers CSV nécessaires à la construction du Gantt.
     *
     * @param global dates de début et de fin
     * @param allocations intervalles d'exécution par processeur
     * @param processus fichier d'entrée contenant les processus soumis
     */
    private record ResultFiles(Path global, Path allocations, Path processus) {
    }
}