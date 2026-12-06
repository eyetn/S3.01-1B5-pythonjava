package launcher.model;

/**
 * Cette classe java sert à stocker les métriques liées à chaque algorithme.
 * Le type record est utilisé ici parce que l'objet Metriques sert seulement à
 * transporter des données qui n'ont pas vocation à être modifiées.
 */
public record Metriques(
        int id,
        String algorithme,
        double tempsAttente,
        double tempsReponse,
        int makespan,
        double energieConsommee,
        double energieDisponible,
        double tauxUtilisation
        ) {

}
