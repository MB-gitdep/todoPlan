# Développement

## Structure du projet

```
todoplan/
├── pom.xml                  construction Maven (produit target/todoplan.war)
├── CHANGELOG.md             historique des versions (affiché aussi dans l'application)
├── db/schema.sql            schéma de la base de données (peut être rejoué sans risque)
├── deploy/                  modèles de configuration : Tomcat, Apache, nginx
├── docs/                    documentation
├── scripts/                 install, deploy, create-user, backup, migrate-from-webbase, run-tests, check-secrets, github-setup,
│                            vault-enable, vault-disable (mode coffre-fort), lib-vault.sh
├── .githooks/               hook pre-commit (contrôle des secrets)
├── .env.example             modèle du fichier .env (le vrai .env est ignoré par git)
├── LICENSE                  licence MIT
└── src/
    ├── main/java/fr/exemple/todoplan/
    │   ├── servlet/         pages : tableau de bord, projets, tâches, agenda, aide, journal, paramètres, connexion...
    │   ├── filter/          réglages, en-têtes de sécurité, protection CSRF, contrôle d'accès
    │   ├── security/        mots de passe, jetons CSRF, limitation des tentatives, sessions
    │   ├── dao/             accès à la base (requêtes préparées, filtrées par propriétaire)
    │   ├── service/         réglages en mémoire, thème CSS, grille d'agenda, export .ics, journal, images
    │   ├── model/           objets métier, énumérations, catalogue des réglages
    │   ├── exception/       ValidationException (message pour l'utilisateur), DataAccessException (technique)
    │   ├── util/            validation des saisies, journalisation sûre, dates
    │   ├── db/              connexion à la base (ressource JNDI de Tomcat)
    │   └── listener/        démarrage et arrêt
    ├── main/webapp/         pages JSP, balises réutilisables (taskTable, projectForm, help), CSS, web.xml
    └── test/java/           tests unitaires
```

## Compiler

```bash
sudo apt install default-jdk-headless maven
mvn clean package        # produit target/todoplan.war, tests compris
```

## Lancer les tests

```bash
./scripts/run-tests.sh                                  # tous les tests
./scripts/run-tests.sh ValidationTest                   # une classe
./scripts/run-tests.sh ValidationTest#titleIsTrimmed    # une seule méthode
./scripts/run-tests.sh --offline                        # sans Maven ni téléchargement
```

Sans Maven, le script utilise `javac` et le JUnit de Debian : `sudo apt install default-jdk-headless junit5 libtomcat10-java`.
Il ne demande ni droits d'administrateur ni base de données. Son code de sortie vaut 0 si tout passe, 1 sinon.

Les 71 tests couvrent la logique qui ne dépend ni de la base ni du serveur : mots de passe, limitation des tentatives, validation,
calcul d'avancement et de retard, grille d'agenda, export `.ics`, réglages, thème, reconnaissance des images, journal.
Les pages (JSP) et les requêtes SQL ne sont pas testées automatiquement : elles sont vérifiées par la recette décrite dans le
[cahier des charges](CAHIER_DES_CHARGES.md) (section 11.2).

## Réglages de l'application

Tous les réglages sont déclarés une seule fois dans `model/Setting.java` (clé, groupe, libellé, texte d'aide, type, valeur par défaut, bornes).
La page `/admin/settings` est construite automatiquement depuis ce catalogue. Pour ajouter un réglage :

1. Ajouter une ligne dans `Setting.java` ;
2. Ajouter un accesseur dans `model/AppSettings.java` si le code en a besoin ;
3. Utiliser `Settings.current().getXxx()` à l'endroit voulu.

La validation, l'aide, le formulaire et le stockage suivent sans autre modification. Le thème visuel est produit par `service/ThemeCss.java`.

## Aide dans les pages

- Infobulle « ? » : `<t:help text="..."/>` (balise `WEB-INF/tags/help.tag`).
- Documentation d'utilisation : `WEB-INF/jsp/help.jsp`.
- Journal : `CHANGELOG.md` est copié dans le WAR à la compilation et lu par `service/ChangelogParser.java`.

## Versions

Le numéro de version suit [SemVer](https://semver.org/lang/fr/) : `MAJEUR.MINEUR.CORRECTIF`.

Pour publier une version :

1. Ajouter l'entrée de la version en haut de `CHANGELOG.md` (sous « Non publié »).
2. Mettre le même numéro dans `pom.xml`. Un test échoue si les deux ne concordent pas.
3. Lancer les tests, puis enregistrer et marquer la version :

```bash
git add -A
git commit -m "Description de la modification"
git tag -a v2.2.0 -m "Version 2.2.0"
git push && git push --tags
```

Messages de commit : courts, à l'impératif, en français. La branche `main` doit toujours être installable.

## Mode coffre-fort (OpenBao)

- `scripts/lib-vault.sh` : fonctions communes (échappement XML, dérivation du modèle de l'agent, rendu du fichier de contexte, attente de todoPlan) et fichier-témoin `/etc/todoplan/vault-managed` lu par `install.sh`.
- **Une seule source de vérité** pour le XML : `deploy/todoplan-context.xml.template`. L'agent en dérive son modèle (`vault_template_from_context`) ; modifier ce fichier suffit pour les deux modes.
- `deploy/vault/` : modèles de la configuration de l'agent et du service systemd.
- Test d'intégration (vrai serveur OpenBao temporaire, faux `systemctl` qui lance réellement l'agent, faux Tomcat) :

```bash
sudo ./tests/vault-integration.sh /chemin/openbao-debian     # 61 contrôles : activation, caractères spéciaux, retour au mode normal, échec simulé, secrets absents des arguments
```

## Secrets et fichier `.env`

- Ne jamais écrire de mot de passe, de clé ou de jeton dans le code, les scripts ou la documentation.
- Les secrets vivent hors du dépôt (`/etc/todoplan/`) ou dans un fichier ignoré par git (`.env`, voir `.env.example`).
- Après avoir cloné le dépôt, activez le contrôle automatique : `git config core.hooksPath .githooks`.
  Chaque commit est alors vérifié par `scripts/check-secrets.sh`.
- Dans un script, ne jamais passer un secret en argument de commande (visible avec `ps`) : utiliser l'entrée standard
  (`printf ... | commande`, document ici « heredoc ») ou une variable lue depuis un fichier protégé.
- Le chargement de `.env` est fait par `scripts/lib-env.sh` : fichier jamais exécuté, clés connues seulement, droits 600 exigés.

## Publier sur GitHub

1. Sur github.com, créer un dépôt **vide** (sans README, sans licence, sans `.gitignore`).
2. Lancer :

```bash
./scripts/github-setup.sh https://github.com/VOTRE-NOM/todoplan.git
```

Le script demande votre nom et votre adresse e-mail s'ils ne sont pas configurés, active le contrôle des secrets, examine tout l'historique (l'envoi est annulé si un secret est trouvé), relie le dossier au dépôt et envoie le code et toutes les versions.
L'option `--rewrite-author` remplace l'identité provisoire des anciens commits par la vôtre (à faire une seule fois, avant le premier envoi).
