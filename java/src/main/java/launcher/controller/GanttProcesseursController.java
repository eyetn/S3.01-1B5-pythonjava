package launcher.controller;

import launcher.model.Allocation;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Scanner;

import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

/**
 * Contrôleur de l'onglet « Vue processeurs » : tableau des processus par CPU et par instant.
 * On peut choisir les CPU affichés, la fenêtre de temps [début, fin[ et la largeur des colonnes.
 */
public class GanttProcesseursController {

    private static final String CONFIG = "python/ressources/config.txt";

    /** Largeur par défaut d'une colonne (valeur du zoom). */
    private static final int LARGEUR_DEFAUT = 30;

    /** Valeur maximale acceptée par les Spinner. */
    private static final int TEMPS_MAX = 10000;

    @FXML
    private ChoiceBox<String> choixAlgorithme;
    @FXML
    private Label messageEtat;
    @FXML
    private GridPane grille;
    @FXML
    private HBox boxCpu;
    @FXML
    private Spinner<Integer> spinnerDebut;
    @FXML
    private Spinner<Integer> spinnerFin;
    @FXML
    private Slider sliderZoom;

    /** Allocations lues dans le fichier de l'algorithme choisi. */
    private ArrayList<Allocation> allocations = new ArrayList<>();

    /** Liste des CPU du fichier (triée, sans doublon). */
    private ArrayList<String> cpus = new ArrayList<>();

    /** Une CheckBox par CPU : casesCpu.get(i) correspond à cpus.get(i). */
    private ArrayList<CheckBox> casesCpu = new ArrayList<>();

    /** Vrai pendant charger() : on ne redessine pas tant que les données ne sont pas prêtes. */
    private boolean enChargement = false;

    /** Écouteur commun : chaque changement redessine le tableau. */
    private Redessineur redessineur = new Redessineur();

    /** Écouteur qui appelle afficher() à chaque changement (CheckBox, Spinner, Slider). */
    private class Redessineur implements ChangeListener<Object> {
        @Override
        public void changed(ObservableValue<?> observable, Object ancienne, Object nouvelle) {
            afficher();
        }
    }

    /** Prépare les contrôles (algorithmes, fenêtre, zoom) puis charge les données. */
    @FXML
    private void initialize() {
        // Les Spinner et le Slider doivent être prêts AVANT le ChoiceBox,
        // car setValue() sur le ChoiceBox déclenche actionChoisir().
        spinnerDebut.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, TEMPS_MAX, 0));
        spinnerFin.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, TEMPS_MAX, 0));
        spinnerDebut.setEditable(true);
        spinnerFin.setEditable(true);
        sliderZoom.setValue(LARGEUR_DEFAUT);

        spinnerDebut.valueProperty().addListener(redessineur);
        spinnerFin.valueProperty().addListener(redessineur);
        sliderZoom.valueProperty().addListener(redessineur);

        choixAlgorithme.getItems().addAll("FIFO", "RoundRobin", "Priorite", "EDF");
        choixAlgorithme.setValue("FIFO");
        charger();
    }

    /** Appelée quand on change d'algorithme. */
    @FXML
    private void actionChoisir() {
        charger();
    }

    /** Appelée par le bouton « Actualiser » : relit le fichier. */
    @FXML
    private void actionActualiser() {
        charger();
    }

    /** Cherche dans config.txt le chemin du fichier d'allocations de l'algorithme. */
    private String cheminAllocations(String algo) throws IOException {
        BufferedReader br = new BufferedReader(new FileReader(CONFIG));
        String ligne = br.readLine();
        while (ligne != null) {
            if (ligne.startsWith("fichier_allocations_" + algo)) {
                br.close();
                return ligne.substring(ligne.indexOf("=") + 1).trim();
            }
            ligne = br.readLine();
        }
        br.close();
        return null;
    }

    /** Lit le fichier d'allocations (id_processus,date_debut,date_fin,id_processeur). */
    private ArrayList<Allocation> lireFichier(String chemin) throws IOException {
        ArrayList<Allocation> resultat = new ArrayList<>();
        Scanner sc = new Scanner(new File(chemin));
        sc.nextLine();                      // on saute l'en-tête
        sc.useDelimiter("[,\\r\\n]+");      // valeurs séparées par une virgule ou un retour à la ligne
        while (sc.hasNext()) {
            String id = sc.next();
            int debut = sc.nextInt();
            int fin = sc.nextInt();
            String cpu = sc.next();
            resultat.add(new Allocation(id, debut, fin, cpu));
        }
        sc.close();
        return resultat;
    }

    /** Liste des CPU, sans doublon, triée. */
    private ArrayList<String> listeCpu(ArrayList<Allocation> liste) {
        ArrayList<String> resultat = new ArrayList<>();
        for (Allocation a : liste) {
            if (!resultat.contains(a.getCpu())) {
                resultat.add(a.getCpu());
            }
        }
        Collections.sort(resultat);
        return resultat;
    }

    /** Position d'un CPU dans la liste (0 pour le premier), -1 s'il n'y est pas. */
    private int position(ArrayList<String> liste, String cpu) {
        for (int i = 0; i < liste.size(); i++) {
            if (liste.get(i).equals(cpu)) {
                return i;
            }
        }
        return -1;
    }

    /** Date de fin la plus grande parmi les allocations (0 s'il n'y en a pas). */
    private int dateFinMax() {
        int finMax = 0;
        for (Allocation a : allocations) {
            if (a.getFin() > finMax) {
                finMax = a.getFin();
            }
        }
        return finMax;
    }

    /** Relit le fichier, recrée les CheckBox, remet la fenêtre à [0, finMax[ puis affiche. */
    private void charger() {
        enChargement = true;
        try {
            lireDonnees();
            creerCasesCpu();
            spinnerDebut.getValueFactory().setValue(0);
            spinnerFin.getValueFactory().setValue(dateFinMax());
        } finally {
            enChargement = false;
        }
        afficher();
    }

    /** Remplit allocations et cpus pour l'algorithme choisi (listes vides en cas d'erreur). */
    private void lireDonnees() {
        String algo = choixAlgorithme.getValue();
        allocations = new ArrayList<>();
        cpus = new ArrayList<>();
        messageEtat.setText("");
        try {
            String chemin = cheminAllocations(algo);
            if (chemin == null) {
                messageEtat.setText("Pas de fichier d'allocations pour " + algo + " dans config.txt");
            } else {
                allocations = lireFichier(chemin);
                cpus = listeCpu(allocations);
            }
        } catch (Exception e) {
            allocations = new ArrayList<>();
            cpus = new ArrayList<>();
            messageEtat.setText("Impossible de lire " + algo + " : " + e.getMessage());
        }
    }

    /** Crée une CheckBox (cochée) par CPU dans boxCpu. */
    private void creerCasesCpu() {
        boxCpu.getChildren().clear();
        casesCpu = new ArrayList<>();
        for (String cpu : cpus) {
            CheckBox c = new CheckBox(cpu);
            c.setSelected(true);                       // avant l'écouteur : pas de redessin inutile
            c.selectedProperty().addListener(redessineur);
            casesCpu.add(c);
            boxCpu.getChildren().add(c);
        }
    }

    /** Liste des CPU dont la CheckBox est cochée (dans l'ordre). */
    private ArrayList<String> cpusAffiches() {
        ArrayList<String> resultat = new ArrayList<>();
        for (int i = 0; i < cpus.size(); i++) {
            if (casesCpu.get(i).isSelected()) {
                resultat.add(cpus.get(i));
            }
        }
        return resultat;
    }

    /** Crée un Label dont la largeur minimale est celle choisie avec le zoom. */
    private Label creerLabel(String texte, int largeur) {
        Label label = new Label(texte);
        label.setMinWidth(largeur);
        return label;
    }

    /** Redessine tout le tableau : CPU cochés, instants de [début, fin[, largeur du zoom. */
    private void afficher() {
        if (enChargement) {
            return;
        }
        grille.getChildren().clear();
        if (allocations.isEmpty()) {
            return;
        }

        int debut = spinnerDebut.getValue();
        int fin = spinnerFin.getValue();
        if (debut >= fin) {
            messageEtat.setText("Fenêtre vide : le début doit être inférieur à la fin");
            return;
        }

        ArrayList<String> affiches = cpusAffiches();
        int largeur = (int) sliderZoom.getValue();

        afficherInstants(debut, fin, largeur);
        afficherNomsCpu(affiches);
        afficherAllocations(affiches, debut, fin, largeur);

        messageEtat.setText("Algorithme : " + choixAlgorithme.getValue()
                + " (instants de " + debut + " à " + fin + " exclu)");
    }

    /** Ligne 0 : les instants de la fenêtre (l'instant t est dans la colonne t - debut + 1). */
    private void afficherInstants(int debut, int fin, int largeur) {
        for (int t = debut; t < fin; t++) {
            grille.add(creerLabel(String.valueOf(t), largeur), t - debut + 1, 0);
        }
    }

    /** Colonne 0 : le nom de chaque CPU affiché (une ligne par CPU coché). */
    private void afficherNomsCpu(ArrayList<String> affiches) {
        for (int k = 0; k < affiches.size(); k++) {
            grille.add(new Label(affiches.get(k)), 0, k + 1);
        }
    }

    /** Dans chaque case, le processus du CPU à cet instant (allocations tronquées à la fenêtre). */
    private void afficherAllocations(ArrayList<String> affiches, int debut, int fin, int largeur) {
        for (Allocation a : allocations) {
            int ligne = position(affiches, a.getCpu());
            if (ligne >= 0) {                                   // CPU coché seulement
                int de = Math.max(a.getDebut(), debut);         // troncature à gauche
                int jusqua = Math.min(a.getFin(), fin);         // troncature à droite
                for (int t = de; t < jusqua; t++) {
                    grille.add(creerLabel(a.getIdProcessus(), largeur), t - debut + 1, ligne + 1);
                }
            }
        }
    }
}