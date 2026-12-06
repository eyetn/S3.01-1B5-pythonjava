
import unittest
from roundrobin import ordonnancer


class TestRoundRobin(unittest.TestCase):

    def setUp(self):
        # Ressources disponibles par défaut
        self.ressources = {
            "processeur": ["CPU1"],
            "ramTotale": 8,
            "energieParProc": 10
        }

        # Énergie suffisante pendant 20 unités de temps
        self.energie = {
            "instant": list(range(20)),
            "energie_disponible": [10] * 20
        }

    def test_aucun_processus(self):
        processus = {
            "id_processus": [],
            "date_soumission": [],
            "duree_execution": [],
            "ram_necessaire": []
        }

        resultat = ordonnancer(
            processus, self.ressources, self.energie
        )

        self.assertEqual(resultat, [])

    def test_un_processus(self):
        processus = {
            "id_processus": ["P1"],
            "date_soumission": [0],
            "duree_execution": [3],
            "ram_necessaire": [2]
        }

        resultat = ordonnancer(
            processus, self.ressources, self.energie, 2
        )

        attendu = [
            ("P1", 0, "CPU1", 2),
            ("P1", 1, "CPU1", 2),
            ("P1", 2, "CPU1", 2)
        ]

        self.assertEqual(resultat, attendu)

    def test_alternance_processus(self):
        processus = {
            "id_processus": ["P1", "P2"],
            "date_soumission": [0, 0],
            "duree_execution": [4, 4],
            "ram_necessaire": [2, 2]
        }

        resultat = ordonnancer(
            processus, self.ressources, self.energie, 2
        )

        attendu = [
            ("P1", 0, "CPU1", 2),
            ("P1", 1, "CPU1", 2),
            ("P2", 2, "CPU1", 2),
            ("P2", 3, "CPU1", 2),
            ("P1", 4, "CPU1", 2),
            ("P1", 5, "CPU1", 2),
            ("P2", 6, "CPU1", 2),
            ("P2", 7, "CPU1", 2)
        ]

        self.assertEqual(resultat, attendu)

    def test_quantum_superieur_a_la_duree(self):
        processus = {
            "id_processus": ["P1", "P2"],
            "date_soumission": [0, 0],
            "duree_execution": [1, 2],
            "ram_necessaire": [2, 2]
        }

        resultat = ordonnancer(
            processus, self.ressources, self.energie, 5
        )

        attendu = [
            ("P1", 0, "CPU1", 2),
            ("P2", 1, "CPU1", 2),
            ("P2", 2, "CPU1", 2)
        ]

        self.assertEqual(resultat, attendu)

    def test_arrivee_pendant_execution(self):
        processus = {
            "id_processus": ["P1", "P2"],
            "date_soumission": [0, 1],
            "duree_execution": [4, 2],
            "ram_necessaire": [2, 2]
        }

        resultat = ordonnancer(
            processus, self.ressources, self.energie, 2
        )

        attendu = [
            ("P1", 0, "CPU1", 2),
            ("P1", 1, "CPU1", 2),
            ("P2", 2, "CPU1", 2),
            ("P2", 3, "CPU1", 2),
            ("P1", 4, "CPU1", 2),
            ("P1", 5, "CPU1", 2)
        ]

        self.assertEqual(resultat, attendu)

    def test_arrivee_en_fin_de_quantum(self):
        processus = {
            "id_processus": ["P1", "P2"],
            "date_soumission": [0, 2],
            "duree_execution": [4, 1],
            "ram_necessaire": [2, 2]
        }

        resultat = ordonnancer(
            processus, self.ressources, self.energie, 2
        )

        attendu = [
            ("P1", 0, "CPU1", 2),
            ("P1", 1, "CPU1", 2),
            ("P2", 2, "CPU1", 2),
            ("P1", 3, "CPU1", 2),
            ("P1", 4, "CPU1", 2)
        ]

        self.assertEqual(resultat, attendu)

    def test_ram_insuffisante(self):
        processus = {
            "id_processus": ["P1"],
            "date_soumission": [0],
            "duree_execution": [2],
            "ram_necessaire": [10]
        }

        resultat = ordonnancer(
            processus, self.ressources, self.energie
        )

        self.assertEqual(resultat, [])

    def test_energie_insuffisante(self):
        processus = {
            "id_processus": ["P1"],
            "date_soumission": [0],
            "duree_execution": [2],
            "ram_necessaire": [2]
        }

        self.energie["energie_disponible"] = [0] * 20

        resultat = ordonnancer(
            processus, self.ressources, self.energie
        )

        self.assertEqual(resultat, [])

    def test_plusieurs_cpu(self):
        self.ressources["processeur"] = ["CPU1", "CPU2"]
        self.energie["energie_disponible"] = [20] * 20

        processus = {
            "id_processus": ["P1", "P2"],
            "date_soumission": [0, 0],
            "duree_execution": [2, 2],
            "ram_necessaire": [2, 2]
        }

        resultat = ordonnancer(
            processus, self.ressources, self.energie
        )

        attendu = [
            ("P1", 0, "CPU1", 2),
            ("P2", 0, "CPU2", 2),
            ("P1", 1, "CPU1", 2),
            ("P2", 1, "CPU2", 2)
        ]

        self.assertEqual(resultat, attendu)

    def test_partage_ram(self):
        self.ressources["processeur"] = ["CPU1", "CPU2"]
        self.energie["energie_disponible"] = [20] * 20

        processus = {
            "id_processus": ["P1", "P2"],
            "date_soumission": [0, 0],
            "duree_execution": [2, 2],
            "ram_necessaire": [6, 6]
        }

        resultat = ordonnancer(
            processus, self.ressources, self.energie
        )

        attendu = [
            ("P1", 0, "CPU1", 6),
            ("P1", 1, "CPU1", 6),
            ("P2", 2, "CPU1", 6),
            ("P2", 3, "CPU1", 6)
        ]

        self.assertEqual(resultat, attendu)


if __name__ == "__main__":
    unittest.main()
