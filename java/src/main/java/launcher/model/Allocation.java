package launcher.model;

/** Une allocation : un processus occupe un processeur d'une date de début à une date de fin. */
public class Allocation {

    private String idProcessus;
    private int debut;
    private int fin;
    private String cpu;

    public Allocation(String idProcessus, int debut, int fin, String cpu) {
        this.idProcessus = idProcessus;
        this.debut = debut;
        this.fin = fin;
        this.cpu = cpu;
    }

    public String getIdProcessus() {
        return idProcessus;
    }

    public int getDebut() {
        return debut;
    }

    public int getFin() {
        return fin;
    }

    public String getCpu() {
        return cpu;
    }
}