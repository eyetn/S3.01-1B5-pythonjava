
from fonction_communes import *

"""
@author Etienne Massonnet 1B5
"""

def ordonnancer(processus, ressources, energie, quantum=2):
    dispo = energie_par_instant(energie)
    derniere = derniere_soumission(processus)
    etat = creer_etat(ressources)
    file_att = []
    allocations = []
    ram = 0
    t = 0
    fini = False

    # Temps d'exécution restant pour chaque processus
    reste = []
    for duree in processus["duree_execution"]:
        reste.append(int(duree))

    while fini == False:

        # Libérer les CPU dont la tranche est terminée
        a_replacer = []

        for cpu in etat:
            if etat[cpu] is not None:
                i, debut, fin = etat[cpu]

                if fin == t:
                    ram = ram - int(processus["ram_necessaire"][i])
                    reste[i] = reste[i] - (fin - debut)
                    etat[cpu] = None

                    # Le processus doit-il encore être exécuté ?
                    if reste[i] > 0:
                        a_replacer.append(i)

        # Ajouter les nouveaux processus
        ajouter_arrivees(processus, file_att, t)

        # Replacer les processus non terminés en fin de file
        file_att.extend(a_replacer)

        maxi = cpu_alimentables(dispo, t, ressources)

        for cpu in etat:
            if etat[cpu] is None and nb_occupes(etat) < maxi:

                # Le premier de la file dont la RAM passe
                choisi = None
                for i in file_att:
                    if ram_ok(i, processus, ram, ressources):
                        choisi = i
                        break

                if choisi is not None:
                    # Démarrer le processus pour une tranche de temps
                    duree = min(quantum, reste[choisi])
                    file_att.remove(choisi)
                    etat[cpu] = (choisi, t, t + duree)
                    ram = ram + int(processus["ram_necessaire"][choisi])

        enregistrer(etat, processus, allocations, t)

        if t > derniere and len(file_att) == 0 and nb_occupes(etat) == 0:
            fini = True

        if t > 1000:    # sécurité contre la boucle infinie
            fini = True

        t = t + 1

    return allocations
