package launcher.controller;
import launcher.model.Allocation;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Scanner;

import javafx.fxml.FXML;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;

/** Contrôleur de l'onglet « Vue processeurs » : tableau des processus par CPU et par instant. */
public class GanttProcesseursController {

    private static final String CONFIG = "python/ressources/config.txt";

    @FXML
    private ChoiceBox<String> choixAlgorithme;
    @FXML
    private Label messageEtat;
    @FXML
    private GridPane grille;

    @FXML
    private void initialize() {
        choixAlgorithme.getItems().addAll("FIFO", "RoundRobin", "Priorite", "EDF");
        choixAlgorithme.setValue("FIFO");
        afficher();
    }

    @FXML
    private void actionChoisir() {
        afficher();
    }

    @FXML
    private void actionActualiser() {
        afficher();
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
        ArrayList<Allocation> allocations = new ArrayList<>();
        Scanner sc = new Scanner(new File(chemin));
        sc.nextLine();                      // on saute l'en-tête
        sc.useDelimiter("[,\\r\\n]+");      // valeurs séparées par une virgule ou un retour à la ligne
        while (sc.hasNext()) {
            String id = sc.next();
            int debut = sc.nextInt();
            int fin = sc.nextInt();
            String cpu = sc.next();
            allocations.add(new Allocation(id, debut, fin, cpu));
        }
        sc.close();
        return allocations;
    }

    /** Liste des CPU, sans doublon, triée. */
    private ArrayList<String> listeCpu(ArrayList<Allocation> allocations) {
        ArrayList<String> cpus = new ArrayList<>();
        for (Allocation a : allocations) {
            if (!cpus.contains(a.getCpu())) {
                cpus.add(a.getCpu());
            }
        }
        Collections.sort(cpus);
        return cpus;
    }

    /** Position d'un CPU dans la liste (0 pour le premier), -1 s'il n'y est pas. */
    private int position(ArrayList<String> cpus, String cpu) {
        for (int i = 0; i < cpus.size(); i++) {
            if (cpus.get(i).equals(cpu)) {
                return i;
            }
        }
        return -1;
    }

    /** Remplit le tableau pour l'algorithme choisi. */
    private void afficher() {
        grille.getChildren().clear();
        String algo = choixAlgorithme.getValue();

        try {
            String chemin = cheminAllocations(algo);
            if (chemin == null) {
                messageEtat.setText("Pas de fichier d'allocations pour " + algo + " dans config.txt");
                return;
            }
            ArrayList<Allocation> allocations = lireFichier(chemin);
            ArrayList<String> cpus = listeCpu(allocations);

            // date de fin la plus grande
            int finMax = 0;
            for (Allocation a : allocations) {
                if (a.getFin() > finMax) {
                    finMax = a.getFin();
                }
            }

            // ligne 0 : les instants (l'instant t est dans la colonne t + 1)
            for (int t = 0; t < finMax; t++) {
                Label temps = new Label(String.valueOf(t));
                temps.setMinWidth(30);
                grille.add(temps, t + 1, 0);
            }

            // colonne 0 : le nom de chaque CPU
            for (int k = 0; k < cpus.size(); k++) {
                grille.add(new Label(cpus.get(k)), 0, k + 1);
            }

            // dans chaque case, le processus qui tourne sur ce CPU à cet instant
            for (Allocation a : allocations) {
                int ligne = position(cpus, a.getCpu()) + 1;
                for (int t = a.getDebut(); t < a.getFin(); t++) {
                    grille.add(new Label(a.getIdProcessus()), t + 1, ligne);
                }
            }

            messageEtat.setText("Algorithme : " + algo);

        } catch (Exception e) {
            messageEtat.setText("Impossible d'afficher " + algo + " : " + e.getMessage());
        }
    }
}