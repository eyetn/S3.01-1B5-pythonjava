
package launcher.model;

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
