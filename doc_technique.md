# Documentation technique 

**Sommaire**
1. [Présentation et lancement](#1-présentation-et-lancement)
2. [Architecture, modèles et données](#2-architecture-modèles-et-données)
3. [Dépendances](#3-dépendances)
4. [Interfaces et composants graphiques](#4-interfaces-et-composants-graphiques)
5. [Fonctionnalités réalisées et répartition](#5-fonctionnalités-réalisées-et-répartition)
6. [Tests manuels, limites et suite](#6-tests-manuels-limites-et-suite)

---

## 1. Présentation et lancement

Quand plusieurs programmes tournent en même temps sur un ordinateur, quelqu'un doit décider lequel s'exécute, à quel moment et sur quel processeur. Cette décision s'appelle l'ordonnancement. Notre application permet de la visualiser et de comparer plusieurs façons de la prendre (FIFO, Round-Robin, EDF et Priorité) sur les mêmes processus. Elle s'adresse à des étudiants qui découvrent le sujet après un cours d'introduction. Elle ajoute deux contraintes : la mémoire (RAM) est partagée, et les processeurs ne peuvent tourner que si l'énergie renouvelable disponible le permet.

Côté Java, l'application propose quatre écrans :
- un onglet *Config*, qui permet de choisir les fichiers et les algorithmes, puis de lancer le calcul ;
- un onglet *Vue processus*, avec le Gantt de chaque processus ;
- un onglet *Vue processeurs*, avec ce que fait chaque processeur à chaque instant ;
- un onglet *Métriques générales*.

### Lancement

Il faut un JDK 21, Maven et Python 3.10 ou plus. On ouvre `java/pom.xml` comme projet Maven, puis on lance la classe `launcher.Main` avec la racine du dépôt comme dossier de travail, 
car tous les chemins sont relatifs à cette racine.

### système d'exploitation

windows, linux

### Données minimales. 

Dans l'onglet Config, choisir les fichiers de python/inputs/Test1/ (processus, ressources, énergie) et les fichiers de sortie, puis lancer l'ordonnancement. 
Résultat attendu : dans Vue processeurs, avec FIFO, CPU1 affiche P1 (7 à 12) puis P3 (12 à 18), et CPU2 affiche P2 (8 à 11).

  
### Vocabulaire

- **Processus** : un programme à exécuter.
- **Processeur (CPU)** : ce qui l'exécute.
- **RAM** : la mémoire que se partagent les processus en cours.
- **Quantum** : le temps maximum accordé à un processus avant de passer au suivant (Round-Robin).
- **Priorité** : les processus dont la valeur est la plus haute passent en premier.
- **Deadline** : la date limite de fin d'un processus (EDF).

## 2. Architecture, modèles et données

Java gère la configuration et l'affichage, Python gère le calcul, et ils échangent des fichiers.

```text
Java (onglet Config) ──écrit──► config.txt
                                    │
processus.csv, ressources.json,     │ lus par
energie.csv ────────────────────────▼
                     Python (main.py → fifo / EDF / roundrobin / priorite)
                                    │ écrit
                                    ▼
      resultats_<algo>_allocations.csv, resultats_<algo>_global.csv, metriques.csv
                                    │ lus par
                                    ▼
          Java (Gantt par processus, tableau par processeur, métriques)
```

### Packages Java

- `launcher.model` : `ModifConfig` (lit et écrit `config.txt`) et `Allocation`.
- `launcher.controller` : un contrôleur par écran.
- `resources/launcher/view` : les fichiers FXML.

Ce découpage modèle / contrôleur / vue suit le principe MVC. 

### Modules Python (`python/src`)

- `main.py` : orchestre les politiques.
- `config_extrude.py` : lit la configuration et les fichiers d'entrée.
- `script_ecriture.py` : écrit les résultats.
- `fifo.py`, `EDF.py`, `roundrobin.py`, `priorite.py` : une politique par fichier.
- `fonction_communes.py` : fonctions partagées (RAM, énergie, libération des CPU).

### Fichiers

| Fichier | Rôle | Emplacement |
|---|---|---|
| `config.txt` | fichiers à lire et à écrire, algorithmes, quantum | `python/ressources/` ou `python/inputs/TestN/` |
| `processus.csv` | id, soumission, durée, RAM, priorité, deadline | `python/inputs/TestN/` |
| `ressources.json` | nombre de CPU, RAM totale, énergie par CPU | `python/inputs/TestN/` |
| `energie.csv` | énergie disponible à chaque instant | `python/inputs/TestN/` |
| `resultats_<algo>_allocations.csv` | id, début, fin, CPU | `python/outputs/TestN/` |
| `resultats_<algo>_global.csv` | id, soumission, début, fin, RAM | `python/outputs/TestN/` |
| `metriques.csv` | attente, réponse, makespan, énergie, taux | `python/outputs/TestN/` |

### Quand chacun travaille

Au lancement du calcul, Java démarre Python dans un thread séparé (`python python/src/main.py`) pour ne pas figer l'interface. Quand Python a fini d'écrire les CSV, les vues Java les relisent.

---
## 3. Dépendances

- **JavaFX (Base, Graphics, Controls)** : composants graphiques.
- **JavaFX FXML** : chargement des vues décrites en FXML.
- **FlexGanttFX (`view` et `extras`)** : diagramme de Gantt de la vue par processus.

---

## 4. Interfaces et composants graphiques

### Gantt par processeur

Classes et fichiers : `GanttProcesseursController`, `Allocation`, `processeur_gantt.fxml`.

- **Question traitée** : que fait chaque processeur, et à quel moment ?
- **Données affichées** : le fichier d'allocations de l'algorithme choisi (id, début, fin, CPU).
- **Composant retenu** : un `GridPane`, avec une ligne par CPU, une colonne par instant, et l'id du processus dans la case.
- **Composants écartés** : le `Canvas`, car l'équipe construit ses vues dans Scene Builder, et FlexGanttFX, trop lourd pour un affichage aussi simple.
- **Pourquoi à la main** : JavaFX n'a pas de composant Gantt standard (axe du temps avec barres).
- **Si les données augmentent** : une case est créée par CPU et par instant, donc le tableau devient large.

### Gantt par processus

Classes et fichiers : `ProcessusGanttController`, `VueGanttProcessus`, `processus-gantt.fxml`.
 
- **Question traitée** : pour chaque processus, quand a-t-il attendu, quand s'est-il exécuté et sur quel CPU, et a-t-il fini ou échoué ?
- **Données affichées** : les fichiers `processus.csv`, `resultats_<algo>_global.csv` et `resultats_<algo>_allocations.csv` de l'algorithme choisi. Une ligne par processus, avec ses périodes d'attente (jaune), d'exécution (bleu), sa fin (vert) ou son échec s'il n'a jamais été exécuté (rouge). L'axe est en unités de temps simulées (t).
- **Composant retenu** : le `GanttChart` de FlexGanttFX, une ligne par processus et une barre par période. Des cases à cocher permettent de choisir les processus affichés, et le bouton  Actualiser  relit les résultats.
- **Composants écartés** : le `GridPane` du Gantt par processeur, illisible quand un processus attend longtemps, et un dessin à la main (`Canvas`, `Rectangle`), où il faudrait coder l'axe, le zoom et le défilement.
- **Pourquoi FlexGanttFX** : JavaFX n'a pas de composant Gantt standard (axe du temps avec barres de longueur proportionnelle à la durée). FlexGanttFX fournit l'axe, le zoom et le défilement.
- **Si les données augmentent** : il y a une ligne et une case à cocher de plus par processus, donc il faut défiler et filtrer. Un seul algorithme est affiché à la fois. Avec un processus très long (`Test5`), les périodes courtes deviennent difficiles à voir sans zoom.

### Métriques générales

#### Visualisations :

Visualisation 1 : Temps d'attente, de réponse et makespan par algorithme

![visualisation 1](/images/vis1.png "Visualisation 1")

Visualisation 2 : Énergie consommée / disponible par algorithme

![visualisation 2](/images/vis2.png "Visualisation 2")

Visualisation 3 : Taux d'utilisation de l'énergie disponible par algorithme

![visualisation 3](/images/vis3.png "Visualisation 3")

- **Questions traitées** : quelles sont les conséquences du choix de la politique d'ordonnancement sur les performances du système ? Quel algorithme est le plus efficace en matière de temps d'attente, de temps de réponse et d'utilisation de l'énergie disponible ?

- **Données affichées** : les données du fichier `metriques.csv` généré par Python, dont le chemin est renseigné dans la configuration. Le taux d'utilisation correspond au rapport entre l'énergie consommée et l'énergie disponible, exprimé en pourcentage.

- **Composant retenu** : trois `BarChart` de JavaFX, utilisant chacun un `CategoryAxis` pour les algorithmes et un `NumberAxis` pour les valeurs numériques. Les graphiques sont disposés dans une `VBox` intégrée à un `ScrollPane`. Les couleurs sont personnalisées en CSS. Le bouton Actualiser permet de relire les résultats.

- **Composants écartés** : le `PieChart`, qui représente principalement des proportions d'un ensemble, et le `LineChart`, davantage adapté à la représentation d'une évolution continue. Un simple `TableView` aurait permis de consulter les valeurs, mais aurait rendu la comparaison visuelle moins immédiate.

- **Pourquoi le BarChart** : les graphiques en barres permettent de comparer directement les performances des différentes politiques d'ordonnancement. L'utilisation d'un composant natif de JavaFX évite également l'ajout d'une dépendance externe.

- **Si les données augmentent** : le nombre de barres augmente avec le nombre d'algorithmes à comparer, ce qui peut réduire la lisibilité des graphiques et des valeurs numériques. En revanche, une augmentation du nombre de processus ou de la durée de simulation n'augmente pas directement le nombre de barres, puisque les métriques sont calculées globalement pour chaque algorithme.


## 5. Fonctionnalités réalisées et répartition

| Fonctionnalité | Fichiers principaux | Qui |
|---|---|---|
| Lecture, exécution et écriture des fichiers, extrude | `config_extrude.py`, `script_ecriture.py` | Tom |
| Politique Priorité | `priorite.py` | Tom |
| Politique Round-Robin | `roundrobin.py` | Etienne |
| Politique FIFO | `fifo.py`, `fonction_communes.py` | Taïna |
| Politique EDF et `main.py` | `EDF.py`, `main.py` | Anthony |
| Gantt par processus | `ProcessusGanttController`, `VueGanttProcessus` | Anthony |
| Gantt par processeur | `GanttProcesseursController`, `Allocation`, `processeur_gantt.fxml` | Taïna |
| Config, lancement de Python, métriques, reste de l'interface | `MainController`, `ModifConfig`, `metriques-generales.fxml` | Etienne et Tom |

## 6. Tests manuels, limites et suite

### Scénarios

1. **Lancement normal** : `Test1`, tous les algorithmes. Les CSV de sortie sont créés et les vues s'affichent.
2. **Fichier manquant** : Python s'arrête sur `FileNotFoundError`. Réaction de l'interface : lance un pop-up qui indique qu'il manque un fichier.
3. **Jeu plus grand** : `Test5` (un processus de durée 250). `le gantt processeur affiche le CPU occupé pendant 250 t mais ne montre pas le processus d'après et le gantt processus fait la même chose et indique qu'il y'a une erreur d'execution `
4. **Échec de Python** : une valeur non numérique dans `processus.csv` provoque une `ValueError`. `le gantt processus renvoie une erreur`

### Limites constatées

- `config.txt` est versionné avec des chemins absolus propres à chaque machine : chaque `git pull` peut casser l'affichage.
- Java passe `param1` à `main.py`, qui l'ignore.
- Après la fin du fichier d'énergie, Priorité semble répéter le profil alors que les autres politiques considèrent l'énergie nulle. Avec `Test5`, les résultats ne sont pas comparables.
- Les erreurs Python s'affichent comme des plantages.
- Le sujet impose `Code/`, `Inputs/` et `Outputs/`, alors que le dépôt utilise `src/`, `inputs/` et `outputs/`.
