package launcher.model;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ModifConfig {
    
    // ? Chemin du fichier a modifier en fonction de l'évolution du code
    private static final String CONFIG_PATH = "python/ressources/config.txt";
    
    /**
     * Lis le fichier de config pour en extraire les couples clé valeur a modifier 
     * (pas sous la forme d'un hasmap pour garder les commentaires)
     * 
     * @return records : List<List<String>> contient les différentes lignes du fichier de config
     */
    public static  List<List<String>> lecture(){
        List<List<String>> records = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(CONFIG_PATH))) {
            String line;
            while ((line = br.readLine()) != null) { // Récupere chaque ligne et utilise = comme séparateur
                String[] values = line.split("=");
                records.add(Arrays.asList(values));
            }
        }catch (Exception e) {
            System.out.println(e);
        }
        return records;
    }

    /**
     * Réecrit le fichier config avec les valeurs rentrer par l'utilisateur
     * @param records : List<List<String>> contient les différentes lignes du fichier de config
     */
    public static void reecriture(List<List<String>> records){
        List<String> lignes = new ArrayList<>();
        for (List<String> ligne : records) {
            lignes.add(String.join("= ", ligne));
        }
        try {
            Files.write(Paths.get(CONFIG_PATH), lignes);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    
    public static void modifConfig(String[] valeurs) {
        List<List<String>> records = lecture();
        int cpt = 0;
        for(int i = 0;i<records.size();i++){
            switch (records.get(i).get(0)) {

                // Configuration de l'ordonnanceur
                case "fichier_processus ":
                    records.get(i).set(1,valeurs[cpt]);
                    cpt++;
                    break;
                case "fichier_ressources ":
                    records.get(i).set(1,valeurs[cpt]);
                    cpt++;
                    break;
                case "energie ":
                    records.get(i).set(1,valeurs[cpt]);
                    cpt++;
                    break;
                case "algorithmes " :
                    records.get(i).set(1,valeurs[cpt]);
                    cpt++;
                    break;

                // Fichiers de sortie pour FIFO
                case "fichier_global_FIFO ":
                    records.get(i).set(1,valeurs[cpt]);
                    cpt++;
                    break; 
                case "fichier_allocations_FIFO ":
                    records.get(i).set(1,valeurs[cpt]);
                    cpt++;
                    break;

                // Fichiers de sortie pour RR
                case "fichier_global_RoundRobin ":
                    records.get(i).set(1,valeurs[cpt]);
                    cpt++;
                    break;
                case "fichier_allocations_RoundRobin ":
                    records.get(i).set(1,valeurs[cpt]);
                    cpt++;
                    break;

                // Fichiers de sortie pour EDF
                case "fichier_global_EDF ":
                    records.get(i).set(1,valeurs[cpt]);
                    cpt++;
                    break;
                case "fichier_allocations_EDF ":
                    records.get(i).set(1,valeurs[cpt]);
                    cpt++;
                    break; 

                // Fichiers de sortie pour Priorite
                case "fichier_global_Priorite ":
                    records.get(i).set(1,valeurs[cpt]);
                    cpt++;
                    break;
                case "fichier_allocations_Priorite ":
                    records.get(i).set(1,valeurs[cpt]);
                    cpt++;
                    break;

                // Fichier métriques commun
                case "fichier_metriques ":
                    records.get(i).set(1,valeurs[cpt]);
                    cpt++;
                    break;

                // Paramètres
                case "quantum ":
                    records.get(i).set(1,valeurs[cpt]);
                    cpt++;
                    break;
                default:
                    break;
            }
        }
        reecriture(records);
    }

    public static void main(String[] args){
        String[] valeurs = new String[14];
        for(int i = 0; i<14;i++ ){
            valeurs[i] = "test";
        }
        modifConfig(valeurs);
    }
}   