package launcher.controller;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TextField;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;
import launcher.model.ModifConfig;

public class MainController {

    @FXML
    private Stage fenetrePrincipale;

    public void setFenetrePrincipale(Stage stage) {
        this.fenetrePrincipale = stage;
        // l'instruction consume permet d'empêcher de propager l'élément
        this.fenetrePrincipale.setOnCloseRequest(e -> {
            e.consume();
            actionQuitter();
        });
    }

    @FXML
    private TextField cheminProcessus;
    @FXML
    private Button btnParcourirProcessus;
    @FXML
    private TextField cheminRessources;
    @FXML
    private Button btnParcourirRessources;
    @FXML
    private TextField cheminEnergie;
    @FXML
    private Button btnParcourirEnergie;

    @FXML
    private TextField cheminDossierSortie;
    @FXML
    private Button btnParcourirDossierSortie;

    @FXML
    private TextField chpQuantum;

    @FXML
    private CheckBox ckbFIFO;
    @FXML
    private CheckBox ckbRR;
    @FXML
    private CheckBox ckbPriorite;
    @FXML
    private CheckBox ckbEDF;

    @FXML
    private Button btnEnvoi;

    /**
     * @return la fenetre qui contient cet ecran (pour les boites de dialogue)
     */
    private Window fenetre() {
        return this.fenetrePrincipale.getOwner();
    }

    @FXML
    private void initialize() {
        cheminProcessus.setEditable(false);
        cheminRessources.setEditable(false);
        cheminEnergie.setEditable(false);
        cheminDossierSortie.setEditable(false);
    }

    private void choisirFichierEntree(TextField champ, String description, String extension) {
        FileChooser choix = new FileChooser();
        choix.setTitle("Choisir un fichier");
        choix.getExtensionFilters().add(new FileChooser.ExtensionFilter(description, extension));
        File actuel = new File(champ.getText());
        if (actuel.getParentFile() != null && actuel.getParentFile().isDirectory()) {
            choix.setInitialDirectory(actuel.getParentFile());
        }
        File fichier = choix.showOpenDialog(fenetre());
        if (fichier != null) {
            champ.setText(fichier.getAbsolutePath());
        }
    }

    /**
     * @author TOM POTTIN Fonction qui permet a l'utilisateur de choisir un
     * dossier avec un DirectoryChooser
     * @param champ
     */
    private void choisirDossier(TextField champ) {
        DirectoryChooser choix = new DirectoryChooser();
        choix.setTitle("Choisir un dossier");

        File actuel = new File(champ.getText()); // Si on avais déjà selectionner un dossier le DirectoryChooser s'ouvre sur l'ancien dossier
        if (actuel.isDirectory()) {
            choix.setInitialDirectory(actuel);
        }

        File dossier = choix.showDialog(this.fenetrePrincipale); // Affiche le directory chooser
        if (dossier != null) {          // null si l'utilisateur annule
            champ.setText(dossier.getAbsolutePath());
        }
    }

    @FXML
    /**
     * @author TOM POTTIN Fonction d'action pour le choix du csv pour les
     * processus
     */
    private void actionParcourirProcessus() {
        choisirFichierEntree(cheminProcessus, "Fichiers CSV", "*.csv");
    }

    @FXML
    /**
     * @author TOM POTTIN Fonction d'action pour le choix du json pour les
     * ressources
     */
    private void actionParcourirRessources() {
        choisirFichierEntree(cheminRessources, "Fichiers JSON", "*.json");
    }

    @FXML
    /**
     * @author TOM POTTIN Fonction d'action pour le choix du csv pour l'énergie
     */
    private void actionParcourirEnergie() {
        choisirFichierEntree(cheminEnergie, "Fichiers CSV", "*.csv");
    }

    @FXML
    /**
     * @author TOM POTTIN Fonction d'action pour le choix du dossier de sortie
     */
    private void actionParcourirDossierSortie() {
        choisirDossier(cheminDossierSortie);
    }

    /**
     * @author ETIENNE MASSONNET Popup de confirmation avant de quitter l'app
     */
    public void actionQuitter() {
        Alert confirm = new Alert(AlertType.CONFIRMATION);
        confirm.setTitle("Fermeture de l'appli");
        confirm.setHeaderText("Voulez-vous réellement quitter ?");
        confirm.initOwner(this.fenetrePrincipale);

        ButtonType btnPT = new ButtonType("Plus tard");

        confirm.getButtonTypes().setAll(btnPT, ButtonType.NO, ButtonType.YES);
        Optional<ButtonType> reponse = confirm.showAndWait();

        if (reponse.orElse(null) == ButtonType.YES) {
            this.fenetrePrincipale.close();
        } else if (reponse.orElse(null) == ButtonType.NO) {
            System.out.println("no no no");
        } else if (reponse.orElse(null) == btnPT) {
            System.out.println("later...");
        }
    }

    @FXML
    /**
     * @author TOM POTTIN Fonction d'action qui récupère les infos des champs,
     * appel la fonction modifConfig qui écrit les infos de l'utilisateur dans
     * le fichier config.txt Puis execute le main python qui lance execute les
     * algos
     */
    private void actionExecuter() {
        if (!champsValides()) {
            return;   // on bloque l'exécution
        }
        String[] valeur = new String[6];
        valeur[0] = cheminProcessus.getText();
        valeur[1] = cheminRessources.getText();
        valeur[2] = cheminEnergie.getText();
        valeur[3] = verifCheck();
        valeur[4] = cheminDossierSortie.getText();
        valeur[5] = chpQuantum.getText();
        ModifConfig.modifConfig(valeur);
        executerCommandePython();
        Alert alerte = new Alert(AlertType.INFORMATION);
        alerte.setTitle("Exécution terminer");
        alerte.setHeaderText("Fin de l'exécution des algorithms d'ordonnancement");
        alerte.initOwner(this.fenetrePrincipale);
        alerte.showAndWait();

    }

    /**
     * @author TOM POTTIN Vérifie que les différents champs indispensable soit
     * bien remplis
     * @return true si tout est rempli, sinon affiche un pop-up et renvoie false
     *
     */
    private boolean champsValides() {
        List<String> manquants = new ArrayList<>();

        if (cheminProcessus.getText().isBlank()) {
            manquants.add("Fichier des processus");
        }
        if (cheminRessources.getText().isBlank()) {
            manquants.add("Fichier des ressources");
        }
        if (cheminEnergie.getText().isBlank()) {
            manquants.add("Fichier d'énergie");
        }
        if (cheminDossierSortie.getText().isBlank()) {
            manquants.add("Dossier de sortie");
        }

        if (verifCheck().isEmpty()) {
            manquants.add("Au moins un algorithme");
        }

        // Le quantum n'est obligatoire que si Round Robin est coché
        if (ckbRR.isSelected()) {
            String q = chpQuantum.getText().trim();
            if (q.isEmpty()) {
                manquants.add("Quantum (obligatoire pour Round Robin)");
            } else {
                try {
                    if (Integer.parseInt(q) <= 0) {
                        manquants.add("Quantum (doit être supérieur à 0)");
                    }
                } catch (NumberFormatException e) {
                    manquants.add("Quantum (doit être un entier)");
                }
            }
        }

        if (!manquants.isEmpty()) {
            Alert alerte = new Alert(AlertType.WARNING);
            alerte.setTitle("Champs manquants");
            alerte.setHeaderText("Impossible de lancer l'exécution");
            alerte.setContentText("Veuillez renseigner :\n- " + String.join("\n- ", manquants));
            alerte.initOwner(this.fenetrePrincipale);
            alerte.showAndWait();
            return false;
        }
        return true;
    }

    /**
     * @author TOM POTTIN Fonction qui vérifie les checkboxs pour savoir quel
     * algo sera executer
     * @return String au format algo,algo...
     */
    private String verifCheck() {
        List<String> ordo = new ArrayList<>();
        if (ckbFIFO.isSelected()) {
            ordo.add("FIFO");
        }
        if (ckbRR.isSelected()) {
            ordo.add("RR");
        }
        if (ckbPriorite.isSelected()) {
            ordo.add("Priorite");
        }
        if (ckbEDF.isSelected()) {
            ordo.add("EDF");
        }
        return String.join(",", ordo);
    }

    /**
     * @author TOM POTTIN & ANDRÉ PENINOU Fonction qui execute le main python
     * pour le lancement des ordonnanceurs
     */
    private void executerCommandePython() {
        // Lancer un script python dans un thread séparé pour ne PAS bloquer l’UI

        // Création du thread
        Thread lanceurPython = new Thread(() -> {
            try {
                // Construire la commande pour lancer python
                List<String> commandePython = List.of("python", "python/src/main.py", "param1");

                // Créer un ProcessBuilder pour pouvoir lancer le script python
                ProcessBuilder pbPython = new ProcessBuilder(commandePython);

                // Démarrer le processus
                Process processPython = pbPython.start();

                // Attendre la fin du processus
                processPython.waitFor();

            } catch (IOException | InterruptedException e) {
                e.printStackTrace();
            }
        });

        // Démarrer le thread
        lanceurPython.start();

        
    }

}
