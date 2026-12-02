package launcher.model;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @author TOM POTTIN
 * ModifConfig 
 * Class qui permet la modification de la configuration stocker dans le fichier config.txt
 */
public class ModifConfig {
    
    // ? Chemin du fichier a modifier en fonction de l'évolution du code
    private static final String CONFIG_PATH = "python/ressources/config.txt";
    
    /**
     * Lis le fichier de config pour en extraire les couples clé valeur a modifier 
     * (pas sous la forme d'un hasmap pour garder les commentaires)
     * 
     * @return records : List<List<String>> contient les différentes lignes du fichier de config
     */
    private static  List<List<String>> lecture(){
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
    private static void reecriture(List<List<String>> records){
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


    /**
     * Modifie le fichier config.txt avec les nouvelles valeurs 
     * Récupère le fichiers config en entier sous la forme de List<List<String>>
     * et modifie les valeurs [1] où [0] = valeur rechercher
     * @param valeurs : String[] qui contient les nouvelles valeurs
     */
    public static void modifConfig(String[] valeurs) {
        List<List<String>> records = lecture();
        for(int i = 0;i<records.size();i++){
            switch (records.get(i).get(0)) {

                // Configuration de l'ordonnanceur
                case "fichier_processus ":
                    records.get(i).set(1,valeurs[0]);
                    
                    break;
                case "fichier_ressources ":
                    records.get(i).set(1,valeurs[1]);
                    
                    break;
                case "energie ":
                    records.get(i).set(1,valeurs[2]);
                    
                    break;
                case "algorithmes " :
                    records.get(i).set(1,valeurs[3]);
                    
                    break;

                // Fichiers de sortie pour FIFO
                case "fichier_global_FIFO ":
                    records.get(i).set(1,valeurs[4]+"/fichier_global_FIFO");
                    
                    break; 
                case "fichier_allocations_FIFO ":
                    records.get(i).set(1,valeurs[4]+"/fichier_allocations_FIFO");
                    
                    break;

                // Fichiers de sortie pour RR
                case "fichier_global_RoundRobin ":
                    records.get(i).set(1,valeurs[4]+"/fichier_global_RoundRobin");
                    
                    break;
                case "fichier_allocations_RoundRobin ":
                    records.get(i).set(1,valeurs[4]+"/fichier_allocations_RoundRobin");
                    
                    break;

                // Fichiers de sortie pour EDF
                case "fichier_global_EDF ":
                    records.get(i).set(1,valeurs[4]+"/fichier_global_EDF");
                    
                    break;
                case "fichier_allocations_EDF ":
                    records.get(i).set(1,valeurs[4]+"/fichier_allocations_EDF");
                    
                    break; 

                // Fichiers de sortie pour Priorite
                case "fichier_global_Priorite ":
                    records.get(i).set(1,valeurs[4]+"/fichier_global_Priorite");
                    
                    break;
                case "fichier_allocations_Priorite ":
                    records.get(i).set(1,valeurs[4]+"/fichier_allocations_Priorite");
                    
                    break;

                // Fichier métriques commun
                case "fichier_metriques ":
                    records.get(i).set(1,valeurs[4]+"/fichier_metriques");
                    
                    break;

                // Paramètres
                case "quantum ":
                    records.get(i).set(1,valeurs[5]);
                    
                    break;
                default:
                    break;
            }
        }
        reecriture(records);
    }
}   