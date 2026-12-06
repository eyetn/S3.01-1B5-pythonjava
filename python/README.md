# SAÉ S3.01 — Visualisation de résultats d’ordonnancement de processus

## Présentation

Ce projet, réalisé dans le cadre du BUT Informatique 2, permet de simuler et de comparer plusieurs politiques d’ordonnancement de processus.

La partie Python assure la lecture des données, l’exécution des algorithmes, le calcul des métriques et l’écriture des résultats dans des fichiers CSV (Ces fichiers peuvent ensuite être exploités par l’application JavaFX pour visualiser et comparer les résultats). Le programme Python peut également être exécuté indépendamment, en ligne de commande.

## Prérequis

- Python 3.10 ou supérieur (utilisation de `match/case`).
- Aucun module externe à installer : le projet utilise la bibliothèque standard de Python.

## Organisation du projet

```text
python/
├── README.md
├── src/
│   ├── main.py                  # Point d’entrée principal
│   ├── config_extrude.py         # Lecture des fichiers d’entrée
│   ├── fonction_communes.py      # Fonctions communes aux ordonnanceurs
│   ├── fifo.py                   # Ordonnancement FIFO
│   ├── roundrobin.py             # Ordonnancement Round Robin
│   ├── EDF.py                    # Ordonnancement EDF
│   ├── priorite.py               # Ordonnancement par priorité
│   ├── calcul_metrique.py        # Calcul des métriques globales
│   ├── script_ecriture.py        # Écriture des résultats CSV
│   ├── test_all.py               # Exécution des jeux de test
│   ├── test_fifo.py
│   ├── test_roundrobin.py
│   ├── test_edf.py
│   └── test_unitaire_priorite.py
├── ressources/                  # Configuration principale et exemples d’entrée
├── inputs/                      # Données d’entrée des cinq jeux de test
│   ├── Test1/
│   ├── Test2/
│   ├── Test3/
│   ├── Test4/
│   └── Test5/
└── outputs/                     # Résultats générés, classés par jeu de test
    ├── Test1/
    ├── Test2/
    ├── Test3/
    ├── Test4/
    └── Test5/
```

## Politiques d’ordonnancement

| Algorithme | Identifiant dans la configuration | Principe |
| --- | --- | --- |
| FIFO | `FIFO` | Sélection des processus dans leur ordre d’arrivée, parmi ceux pouvant être lancés. |
| Round Robin | `RR` | Attribution d’un quantum de temps à un processus, puis remise en fin de file si son exécution n’est pas terminée. |
| Earliest Deadline First | `EDF` | Sélection en fonction de la date butoir la plus proche. |
| Priorité | `Priorite` | Sélection en fonction de la priorité, les valeurs les plus élevées étant prioritaires. |

Les politiques prennent en compte les processeurs, la RAM et l’énergie disponible pour décider des allocations. FIFO et EDF sont non préemptifs dans cette implémentation ; Round Robin découpe les exécutions en tranches de temps.

## Fichiers d’entrée

Chaque jeu de test contient les quatre fichiers suivants :

| Fichier | Contenu |
| --- | --- |
| `ressources.json` | Nombre de processeurs, RAM totale, énergie nécessaire par processeur et identifiants des processeurs. |
| `processus.csv` | Identifiant, date de soumission, durée d’exécution, RAM nécessaire, priorité et date butoir de chaque processus. |
| `energie.csv` | Énergie renouvelable disponible à chaque instant. |
| `config.txt` | Chemins des fichiers, algorithmes à exécuter et quantum. |

Les dates et durées sont exprimées en unités de temps. Les fichiers CSV utilisent la virgule comme séparateur.

### Exemple de ressources (`ressources.json`)

```json
{
  "nbProcesseurs": 2,
  "ramTotale": 1024,
  "energieParProc": 40,
  "processeur": ["CPU1", "CPU2"]
}
```

### Exemple de processus (`processus.csv`)

```csv
id_processus,date_soumission,duree_execution,ram_necessaire,priorite,date_butoir
P1,0,5,512,10,20
P2,1,3,256,5,15
P3,2,6,1024,7,30
```

### Profil énergétique (`energie.csv`)

```csv
instant,energie_disponible
0,0
1,0
2,0
```

Cet extrait illustre uniquement le format. Utiliser un profil complet de 24 instants (0 à 23), comme dans les jeux de test fournis.

## Configuration

Le fichier `python/ressources/config.txt` est utilisé par défaut par `main.py`. Il peut être renseigné depuis l’application Java ou manuellement.

Exemple de configuration pour les quatre politiques et le jeu de test 1 :

```ini
# Fichiers d’entrée
fichier_processus = python/inputs/Test1/processus.csv
fichier_ressources = python/inputs/Test1/ressources.json
energie = python/inputs/Test1/energie.csv
algorithmes = FIFO,RR,Priorite,EDF

# Sorties FIFO
fichier_global_FIFO = python/outputs/Test1/resultats_fifo_global.csv
fichier_allocations_FIFO = python/outputs/Test1/resultats_fifo_allocations.csv

# Sorties Round Robin
fichier_global_RoundRobin = python/outputs/Test1/resultats_roundrobin_global.csv
fichier_allocations_RoundRobin = python/outputs/Test1/resultats_roundrobin_allocations.csv

# Sorties EDF
fichier_global_EDF = python/outputs/Test1/resultats_EDF_global.csv
fichier_allocations_EDF = python/outputs/Test1/resultats_EDF_allocations.csv

# Sorties Priorité
fichier_global_Priorite = python/outputs/Test1/resultats_Priorite_global.csv
fichier_allocations_Priorite = python/outputs/Test1/resultats_Priorite_allocations.csv

# Métriques communes
fichier_metriques = python/outputs/Test1/metriques.csv

# Paramètres
quantum = 2
```

Le séparateur entre une clé et sa valeur est `=`. Les algorithmes sont séparés par des virgules. Le quantum doit être un entier strictement positif pour Round Robin. Ne déclarer chaque clé qu’une seule fois et renseigner tous les chemins nécessaires aux politiques sélectionnées.

## Exécution

Toutes les commandes suivantes sont à exécuter depuis la racine du projet, c’est-à-dire le répertoire parent de `python/`. Si la partie Python est extraite séparément, placer son contenu dans un dossier nommé `python` et se placer dans son répertoire parent.

### Lancer la simulation principale

Après avoir renseigné `python/ressources/config.txt` :

```bash
python3 python/src/main.py
```

Pour utiliser directement la configuration du Test1, il est également possible de la copier dans le fichier principal (cette opération remplace la configuration existante) :

```bash
cp python/inputs/Test1/config.txt python/ressources/config.txt
python3 python/src/main.py
```

Le programme exécute successivement les politiques sélectionnées sur les mêmes données d’entrée, écrit les résultats propres à chaque politique et regroupe les métriques dans un fichier commun.

### Exécuter un jeu de test spécifique

```bash
python3 python/src/test_all.py python/inputs/Test1/config.txt
```

### Exécuter les cinq jeux de test

```bash
python3 python/src/test_all.py
```

Les fichiers obtenus sont enregistrés dans les sous-répertoires correspondants de `python/outputs/`.

## Fichiers de sortie

Chaque politique produit deux fichiers CSV. Un troisième type de fichier regroupe les métriques de toutes les politiques exécutées.

### Informations globales par processus

```csv
id_processus,date_soumission,date_debut,date_fin,ram
```

Ce fichier contient la date de soumission, le premier début d’exécution, la dernière fin d’exécution observée et la RAM du processus.

### Allocations détaillées

```csv
id_processus,date_debut,date_fin,id_processeur
```

Chaque ligne décrit une période d’exécution d’un processus sur un processeur. La date de fin est exclusive. Ces informations permettent notamment de construire les diagrammes de Gantt.

### Métriques globales

```csv
id,type_ordonnanceur,temps_attente_moyen,temps_reponse_moyen,makespan,energie_consommee_totale,energie_disponible_totale,taux_utilisation
```

| Métrique | Calcul dans le programme |
| --- | --- |
| Temps d’attente moyen | Moyenne du temps écoulé entre soumission et dernière fin observée, hors temps d’exécution. |
| Temps de réponse moyen | Moyenne du délai entre soumission et première exécution. |
| Makespan | Intervalle entre le premier début et la dernière fin d’exécution observés. |
| Énergie consommée totale | Nombre de pas de temps-processeur actifs multiplié par l’énergie nécessaire par processeur. |
| Énergie disponible totale | Somme de l’énergie disponible entre la première soumission retenue et la dernière fin observée. |
| Taux d’utilisation | Rapport énergie consommée / énergie disponible (0 si le dénominateur est nul). |

Le taux est enregistré sous forme de ratio, et non de pourcentage. Le fichier des métriques est réinitialisé lors de l’écriture du premier résultat d’une nouvelle simulation, puis complété pour les politiques suivantes.

## Tests

### Tests unitaires

Les quatre ordonnanceurs disposent de tests unitaires écrits avec `unittest`.

```bash
python3 -m unittest discover -s python/src -p 'test_*.py' -v
```

Pour tester uniquement Round Robin :

```bash
python3 -m unittest discover -s python/src -p 'test_roundrobin.py' -v
```

### Jeux de données

| Jeu de test | Situation étudiée |
| --- | --- |
| Test1 | Cas classique avec trois processus et un profil énergétique variable. |
| Test2 | Exécution d’un seul processus. |
| Test3 | Absence d’énergie disponible. |
| Test4 | Absence de RAM disponible. |
| Test5 | Présence d’un processus de longue durée (250 unités de temps). |

Ces jeux permettent de comparer plusieurs politiques sur des entrées identiques et d’observer leur comportement lorsque les ressources sont insuffisantes.