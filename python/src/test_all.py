import os
import sys

from config_extrude import *
from EDF import ordonnancer as ordonnancer_edf
from fifo import ordonnancer as ordonnancer_fifo
from priorite import ordonnanceur_priorite
from roundrobin import *
from script_ecriture import detail_info, global_info, metriques_global

Dossier_src = os.path.dirname(os.path.abspath(__file__))
Racine = os.path.dirname(os.path.dirname(Dossier_src))
sys.path.insert(0, Dossier_src)


def chemin(p, sortie=False):
    c = p if os.path.isabs(p) else os.path.join(Racine, p)
    if sortie:
        os.makedirs(os.path.dirname(c), exist_ok=True)
    elif not os.path.isfile(c):
        raise FileNotFoundError(f"Fichier introuvable : {c}")
    return c


def formater(proc, allocs):
    ram = dict(zip(proc["id_processus"], map(int, proc["ram_necessaire"])))
    res = [(i, int(d), None, ram[i])
           for i, d in zip(proc["id_processus"], proc["date_soumission"])]

    for item in allocs:
        if len(item) == 3:
            pid, t, cpu = item
            res.append((pid, int(t), cpu, ram[pid]))
        elif len(item) == 4:
            pid, v2, v3, v4 = item
            if isinstance(v3, str) and not v3.isdigit():
                res.append((pid, int(v2), v3, int(v4)))
            elif isinstance(v2, str) and not v2.isdigit():
                res += [(pid, t, v2, ram[pid]) for t in range(int(v3), int(v4))]
            else:
                res += [(pid, t, v4, ram[pid]) for t in range(int(v2), int(v3))]

    pids_executes = {pid for pid, _, cpu, _ in res if cpu is not None}
    return [ligne for ligne in res if ligne[0] in pids_executes]


def main(config_path="python/ressources/config.txt"):
    os.chdir(Racine)
    config_path = chemin(config_path)
    cfg = config_ordonnanceur(config_path)

    if "fichier_metriques" in cfg:
        chemin(cfg["fichier_metriques"][0], sortie=True)

    res_path, proc_path, en_path = (chemin(cfg[k]) for k in
                                    ("fichier_ressources", "fichier_processus", "energie"))
    ressources = ressources_json(res_path)
    processus = content_csv(proc_path)
    energies = content_csv(en_path)

    premier_algo = True

    for algo in ",".join(cfg["algorithmes"]).replace(" ", "").upper().split(","):
        if algo == "FIFO":
            s = {k: chemin(v, sortie=True) for k, v in config_sortieFIFO(config_path).items()}
            r = formater(processus, ordonnancer_fifo(processus, ressources, energies))
            nom = "FIFO"
        elif algo == "RR":
            s = {k: chemin(v, sortie=True) for k, v in config_sortieRR(config_path).items()}
            q = int(config_quantum(config_path)["quantum"])
            r = formater(processus, ordonnancer(processus, ressources, energies, q))
            nom = "RoundRobin"
        elif algo in ("EDF", "EFF"):
            s = {k: chemin(v, sortie=True) for k, v in config_sortieEDF(config_path).items()}
            r = formater(processus, ordonnancer_edf(processus, ressources, energies))
            nom = "EDF"
        elif algo == "PRIORITE":
            s = {k: chemin(v, sortie=True) for k, v in config_sortiePriorite(config_path).items()}
            r = ordonnanceur_priorite(en_path, proc_path, res_path)
            pids_executes = {pid for pid, _, cpu, _ in r if cpu is not None}
            r = [ligne for ligne in r if ligne[0] in pids_executes]
            nom = "Priorite"
        else:
            continue

        if not r:
            print(f"Aucune allocation générée pour {nom}")

        global_info(s[f"fichier_global_{nom}"], r)
        detail_info(s[f"fichier_allocations_{nom}"], r)
        metriques_global(config_path, r, nom, ecrase=premier_algo)
        premier_algo = False


if __name__ == "__main__":
    if len(sys.argv) > 1:
        main(sys.argv[1])
    else:
        inputs = os.path.join(Racine, "python", "inputs")
        for dossier in sorted(os.listdir(inputs)):
            cfg = os.path.join(inputs, dossier, "config.txt")
            if os.path.isfile(cfg):
                print(f"{dossier}")
                main(cfg)