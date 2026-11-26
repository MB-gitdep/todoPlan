# todoPlan

Application web pour gérer des projets et des tâches, avec un agenda. Elle s'installe sur votre propre serveur : vos données restent chez vous.

*English: todoPlan is a self-hosted web application to manage projects and tasks, with a calendar view. It runs on Debian (Java, Tomcat, PostgreSQL). The documentation is in French.*

## À quoi ça sert

- Regrouper des tâches en projets.
- Donner à chaque tâche une date de début, une date de fin prévue, une priorité et des étapes.
- Voir toutes les échéances dans un agenda (par mois ou par semaine) et les exporter vers un autre agenda (fichier `.ics`).
- Suivre l'avancement et repérer ce qui est en retard.

Chaque utilisateur ne voit que ses propres projets et tâches : il n'y a pas de partage entre utilisateurs.

L'application est livrée avec une aide intégrée (documentation, infobulles, journal des modifications) et une page de réglages :
nom, logo, icône, couleurs, limites, sécurité.

## Ce qu'il faut

- Un serveur ou une machine virtuelle sous **Debian 12 ou 13**.
- Un accès administrateur (la commande `sudo`) et une connexion à internet pendant l'installation.

L'installation ajoute toute seule ce dont l'application a besoin : Java, le serveur Tomcat, la base de données PostgreSQL et Maven.

## Installation

1. Installer git et télécharger le projet :

   ```bash
   sudo apt install git
   git clone https://github.com/VOTRE-NOM/todoplan.git
   cd todoplan
   ```

2. Lancer l'installation (quelques minutes) :

   ```bash
   sudo ./scripts/install.sh
   ```

   Le script installe les logiciels, crée la base de données avec un mot de passe généré automatiquement, compile l'application et la démarre.
   Il peut être relancé sans risque.

3. Créer le premier compte, qui sera administrateur :

   ```bash
   sudo ./scripts/create-user.sh admin ADMIN
   ```

   Le script demande le mot de passe (12 caractères au minimum).

4. Ouvrir l'application depuis le serveur : <http://127.0.0.1:18080/todoplan/>

Par défaut, l'application n'est accessible que depuis le serveur lui-même. Pour l'ouvrir aux autres ordinateurs, il faut la placer
derrière un site sécurisé (HTTPS) : voir [docs/INSTALLATION.md](docs/INSTALLATION.md).

## Utilisation

Connectez-vous, créez un projet, ajoutez-y des tâches avec leurs dates, puis ouvrez l'agenda.
Le menu **Aide** explique chaque fonction ; les icônes **?** à côté des champs donnent des explications ponctuelles.

## Régler l'application

Les administrateurs ont un menu **Paramètres** pour changer, sans toucher au serveur : le nom, le logo, l'icône de l'onglet, les couleurs
et la police, la vue d'agenda par défaut, le fuseau horaire, le nombre maximal de projets et de tâches, et les règles de connexion.

## Mettre à jour

```bash
git pull
sudo ./scripts/deploy.sh
```

Le script compile, lance les tests, met la base de données à jour puis redémarre l'application. Si un test échoue, rien n'est installé.

## Sauvegarder

Toutes les données sont dans la base PostgreSQL `todoplan` :

```bash
sudo ./scripts/backup.sh
```

Le fichier est rangé dans `/var/backups/todoplan`, lisible par l'administrateur seulement (il contient les mots de passe sous forme chiffrée). Copiez-le sur une autre machine.

## Coffre-fort de secrets (facultatif)

Par défaut, le mot de passe de la base de données est dans un fichier protégé (`/etc/todoplan/db.password`). Si vous utilisez le
coffre-fort OpenBao du projet **openbao-debian**, todoPlan peut y ranger ce mot de passe à la place :

```bash
sudo ./scripts/vault-enable.sh --tools /chemin/openbao-debian
```

Le script fait tout, vérifie que todoPlan fonctionne toujours et **revient en arrière tout seul** si ce n'est pas le cas.
`sudo ./scripts/vault-disable.sh` revient au mode normal. Détails : [docs/INSTALLATION.md](docs/INSTALLATION.md).

## Documentation

| Document | Contenu |
|---|---|
| [docs/INSTALLATION.md](docs/INSTALLATION.md) | Ouvrir l'application sur internet (HTTPS), restaurer une sauvegarde, résoudre un problème |
| [docs/SECURITE.md](docs/SECURITE.md) | Protections en place, limites, signaler une faille |
| [docs/DEVELOPPEMENT.md](docs/DEVELOPPEMENT.md) | Structure du code, tests, versions, publication sur GitHub |
| [docs/CAHIER_DES_CHARGES.md](docs/CAHIER_DES_CHARGES.md) | Spécification complète du projet |
| [CHANGELOG.md](CHANGELOG.md) | Historique des versions |

## Sécurité

Les mots de passe sont stockés sous forme chiffrée, les connexions sont limitées en cas d'échecs répétés, et chaque utilisateur est isolé des autres.

Aucun secret n'est dans le code : le mot de passe de la base est généré à l'installation et rangé hors du projet, et tout fichier de secrets (`.env`, clés, sauvegardes) est exclu de git. Un contrôle automatique bloque l'envoi d'un secret par erreur.

Pour signaler une faille de sécurité, n'ouvrez pas d'« issue » publique : voir [docs/SECURITE.md](docs/SECURITE.md).

## Technologies

Java 17, Servlets et JSP (Tomcat 10.1), PostgreSQL, Maven. Pas de JavaScript côté navigateur.

## Licence

Logiciel libre sous licence MIT : vous pouvez l'utiliser, le modifier et le redistribuer, y compris pour un usage commercial, à condition de conserver la mention de copyright. Voir le fichier [LICENSE](LICENSE).
