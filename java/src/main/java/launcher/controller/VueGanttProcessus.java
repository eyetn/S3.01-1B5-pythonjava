package launcher.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.flexganttfx.model.Activity;
import com.flexganttfx.model.Layer;
import com.flexganttfx.model.Row;
import com.flexganttfx.model.activity.MutableActivityBase;
import com.flexganttfx.model.dateline.SimpleUnitDatelineModel;
import com.flexganttfx.model.layout.GanttLayout;
import com.flexganttfx.model.timeline.SimpleUnitTimelineModel;
import com.flexganttfx.model.util.SimpleUnit;
import com.flexganttfx.view.GanttChart;
import com.flexganttfx.view.graphics.renderer.ActivityBarRenderer;

import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

/**
 * Construit et affiche le diagramme de Gantt des processus avec FlexGanttFX.
 * 
 * Les intervalles proviennent des fichiers CSV de résultats , différent statut
 * attente, exécution, fin et échec.
 * @author Anthony
 */
final class VueGanttProcessus {

    private final StackPane container;
    private List<Processus> processus = List.of();

    /**
     * Crée la vue et affiche son message initial.
     *
     * @param container conteneur JavaFX dans lequel afficher le Gantt
     */
    VueGanttProcessus(StackPane container) {
        this.container = container;
        container.getChildren().setAll(new Label("Lancez un algorithme dans Config pour afficher le Gantt."));
    }

    /**
     * Lit les CSV d'entrée et de résultats et prépare les données à afficher.
     *
     * @param globalFile CSV des dates de début et de fin
     * @param allocationFile CSV des intervalles d'exécution par processeur
     * @param processFile CSV d'entrée (dates de soumission, repère les processus non exécutés)
     * @return identifiants des processus du fichier d'entrée
     * @throws IOException si un fichier est illisible, mal formé ou incohérent
     */
    List<String> load(Path globalFile, Path allocationFile, Path processFile) throws IOException {
        Map<String, Processus> parId = new LinkedHashMap<>();
        try {
            for (Map<String, String> ligne : readCsv(processFile, "id_processus", "date_soumission")) {
                parId.put(ligne.get("id_processus"), new Processus(
                        ligne.get("id_processus"), Long.parseLong(ligne.get("date_soumission"))));
            }
            for (Map<String, String> ligne : readCsv(globalFile, "id_processus", "date_debut", "date_fin")) {
                Processus p = parId.get(ligne.get("id_processus"));
                if (p == null) {
                    throw new IOException("Processus absent du fichier d'entrée : " + ligne.get("id_processus"));
                }
                p.start = Long.parseLong(ligne.get("date_debut"));
                p.end = Long.parseLong(ligne.get("date_fin"));
                p.failed = false;
            }
            for (Map<String, String> ligne : readCsv(allocationFile,
                    "id_processus", "date_debut", "date_fin", "id_processeur")) {
                Processus p = parId.get(ligne.get("id_processus"));
                if (p != null) {
                    p.intervals.add(new Intervalle(Long.parseLong(ligne.get("date_debut")),
                            Long.parseLong(ligne.get("date_fin")), ligne.get("id_processeur")));
                }
            }
        } catch (NumberFormatException e) {
            throw new IOException("Valeur numérique invalide dans les fichiers de résultats", e);
        }

        long fin = parId.values().stream().mapToLong(p -> Math.max(p.submission, p.end)).max().orElse(0);
        for (Processus p : parId.values()) {
            p.intervals.sort(Comparator.comparingLong(Intervalle::start));
            if (p.failed) {
                p.end = fin;
            }
        }
        processus = List.copyOf(parId.values());
        return processus.stream().map(p -> p.id).toList();
    }

    /**
     * Affiche les processus sélectionnés et cadre l'axe temporel sur leur plage.
     *
     * @param selection identifiants des processus à afficher
     */
    void show(Set<String> selection) {
        List<Processus> visibles = processus.stream().filter(p -> selection.contains(p.id)).toList();
        if (visibles.isEmpty()) {
            container.getChildren().setAll(new Label("Aucun processus à afficher."));
            return;
        }

        LigneProcessus root = new LigneProcessus("Processus");
        root.setExpanded(true);
        Layer layer = new Layer("Exécution et attente");
        GanttChart<LigneProcessus> chart = new GanttChart<>(root);
        chart.getLayers().add(layer);

        long first = visibles.stream().mapToLong(p -> p.submission).min().getAsLong();
        long last = Math.max(first + 1, visibles.stream().mapToLong(p -> p.end).max().getAsLong());

        for (Processus p : visibles) {
            List<ActiviteProcessus> activites = new ArrayList<>();
            Set<String> processeurs = new LinkedHashSet<>();
            long curseur = p.submission;
            long attente = 0;
            long execution = 0;

            for (Intervalle i : p.intervals) {
                if (i.start() > curseur) {
                    attente += i.start() - curseur;
                    activites.add(new ActiviteAttente(
                            "En attente (" + (i.start() - curseur) + " t)", curseur, i.start()));
                }
                execution += i.end() - i.start();
                activites.add(new ActiviteExecution(
                        i.processor() + " (" + (i.end() - i.start()) + " t)", i.start(), i.end()));
                processeurs.add(i.processor());
                curseur = Math.max(curseur, i.end());
            }

            String libelle;
            if (p.failed) {
                if (p.end > curseur) {
                    activites.add(new ActiviteAttente("En attente", curseur, p.end));
                }
                activites.add(new ActiviteEchec("Échec", p.end, p.end + 1));
                libelle = String.format("%s — soumis t=%d, échec (non exécuté) à t=%d",
                        p.id, p.submission, p.end);
            } else {
                activites.add(new ActiviteTerminee("Terminée à t=" + p.end, p.end, p.end + 1));
                libelle = String.format(
                        "%s — soumis t=%d, début t=%d, fin t=%d, exécution %d t, attente %d t, CPU %s",
                        p.id, p.submission, p.start, p.end, execution, attente, String.join(", ", processeurs));
            }

            LigneProcessus ligne = new LigneProcessus(libelle);
            activites.forEach(a -> ligne.addActivity(layer, a));
            root.getChildren().add(ligne);
        }

        enregistrerRendu(chart, ActiviteAttente.class, "En attente", "#F2C94C");
        enregistrerRendu(chart, ActiviteExecution.class, "Exécution", "#4A90E2");
        enregistrerRendu(chart, ActiviteTerminee.class, "Terminée", "#27AE60");
        enregistrerRendu(chart, ActiviteEchec.class, "Échec", "#EB5757");

        chart.getTimeline().setModel(new SimpleUnitTimelineModel());
        chart.getTimeline().getDateline().setModel(new SimpleUnitDatelineModel());
        var modele = chart.getTimeline().getModel();
        modele.setHorizonStartTime(instantForTick(first));
        modele.setHorizonEndTime(instantForTick(last + 1));
        modele.setStartTime(instantForTick(first));
        chart.getTimeline().showRange(instantForTick(first), instantForTick(last + 1));
        container.getChildren().setAll(chart);
    }

    /**
     * Associe à un type d'activité un rendu en barre d'une couleur donnée.
     *
     * @param <A> type d'activité
     * @param chart diagramme concerné
     * @param type classe des activités à colorer
     * @param nom nom du rendu
     * @param couleur couleur de remplissage (la bordure est la même, en plus sombre)
     */
    private static <A extends Activity> void enregistrerRendu(
            GanttChart<LigneProcessus> chart, Class<A> type, String nom, String couleur) {
        Color color = Color.web(couleur);
        ActivityBarRenderer<A> rendu = new ActivityBarRenderer<>(chart.getGraphics(), nom);
        rendu.setFill(color);
        rendu.setStroke(color.darker());
        rendu.setGlossy(false);
        chart.getGraphics().setActivityRenderer(type, GanttLayout.class, rendu);
    }

    /**
     * Convertit un instant de simulation en instant utilisé par FlexGanttFX.
     *
     * @param tick instant discret de la simulation
     * @return instant FlexGanttFX correspondant
     */
    private static Instant instantForTick(long tick) {
        return Instant.ofEpochMilli(Math.multiplyExact(tick, SimpleUnit.ONE.getMillis()));
    }

    /**
     * Lit un CSV simple (séparateur virgule) : chaque ligne devient une table nom de colonne → valeur.
     *
     * @param file fichier à lire
     * @param requises colonnes qui doivent figurer dans l'en-tête
     * @return lignes de données (sans l'en-tête)
     * @throws IOException si le fichier est vide, une colonne manque ou une ligne est trop courte
     */
    private static List<Map<String, String>> readCsv(Path file, String... requises) throws IOException {
        List<String> lignes = Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                .filter(l -> !l.isBlank()).toList();
        if (lignes.isEmpty()) {
            throw new IOException("Le fichier CSV est vide : " + file);
        }
        List<String> entete = Arrays.stream(lignes.get(0).replace("﻿", "").split(",", -1))
                .map(String::trim).toList();
        for (String requise : requises) {
            if (!entete.contains(requise)) {
                throw new IOException("Colonne CSV manquante : " + requise + " dans " + file);
            }
        }
        List<Map<String, String>> resultat = new ArrayList<>();
        for (String ligne : lignes.subList(1, lignes.size())) {
            String[] cellules = ligne.split(",", -1);
            if (cellules.length < entete.size()) {
                throw new IOException("Ligne CSV incomplète dans " + file + " : " + ligne);
            }
            Map<String, String> valeurs = new HashMap<>();
            for (int i = 0; i < entete.size(); i++) {
                valeurs.put(entete.get(i), cellules[i].trim());
            }
            resultat.add(valeurs);
        }
        return resultat;
    }

    /** Intervalle d'exécution continue d'un processus sur un processeur : [start, end[. */
    private record Intervalle(long start, long end, String processor) {
    }

    /** Données d'un processus ; {@code failed} reste vrai tant qu'aucune ligne de résultat ne l'a rencontré. */
    private static final class Processus {
        final String id;
        final long submission;
        long start;
        long end;
        boolean failed = true;
        final List<Intervalle> intervals = new ArrayList<>();

        Processus(String id, long submission) {
            this.id = id;
            this.submission = submission;
            this.start = submission;
            this.end = submission;
        }
    }

    /** Ligne hiérarchique FlexGanttFX représentant un processus. */
    private static final class LigneProcessus extends Row<LigneProcessus, LigneProcessus, ActiviteProcessus> {
        private LigneProcessus(String name) {
            super(name);
            setLayout(new GanttLayout());
        }
    }

    /** Activité positionnée sur l'axe des instants simulés (une sous-classe par état pour choisir la couleur). */
    private abstract static class ActiviteProcessus extends MutableActivityBase<Void> {
        private ActiviteProcessus(String name, long start, long end) {
            super(name, instantForTick(start), instantForTick(end));
        }
    }

    /** Période pendant laquelle le processus attend un processeur. */
    private static final class ActiviteAttente extends ActiviteProcessus {
        private ActiviteAttente(String n, long s, long e) { super(n, s, e); }
    }

    /** Période pendant laquelle le processus s'exécute sur un processeur. */
    private static final class ActiviteExecution extends ActiviteProcessus {
        private ActiviteExecution(String n, long s, long e) { super(n, s, e); }
    }

    /** Marqueur de fin d'un processus terminé. */
    private static final class ActiviteTerminee extends ActiviteProcessus {
        private ActiviteTerminee(String n, long s, long e) { super(n, s, e); }
    }

    /** Marqueur d'échec d'un processus qui n'a jamais été exécuté. */
    private static final class ActiviteEchec extends ActiviteProcessus {
        private ActiviteEchec(String n, long s, long e) { super(n, s, e); }
    }
}