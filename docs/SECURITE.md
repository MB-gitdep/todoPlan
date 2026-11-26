# Sécurité

## Protections en place

| Risque | Mesure |
|---|---|
| Vol de mots de passe | Mots de passe jamais stockés en clair : empreinte PBKDF2-HMAC-SHA256 (210 000 itérations, sel propre à chaque mot de passe) |
| Devinette de mot de passe | Trois compteurs d'échecs sur 15 minutes (réglable) : même adresse + même identifiant (5 échecs par défaut), toute une adresse qui change d'identifiant (4 fois plus), tout un identifiant attaqué depuis plusieurs adresses (10 fois plus). Message d'erreur identique que le compte existe ou non |
| Injection SQL | Requêtes préparées partout ; statuts, priorités, couleurs et tris viennent de listes fermées |
| Injection de code dans les pages (XSS) | Tout texte affiché est échappé ; politique de sécurité du navigateur sans script ni style dans les pages ; scriptlets Java interdits dans les JSP |
| Actions forcées depuis un autre site (CSRF) | Jeton secret par session sur chaque formulaire ; cookie `SameSite=Lax` |
| Vol ou fixation de session | Cookie `HttpOnly`, nouvel identifiant à la connexion, jamais dans l'adresse, expiration après inactivité (30 minutes, réglable) |
| Session anonyme en masse | Avant connexion, la session ne dure que 10 minutes (elle ne contient que le jeton du formulaire) |
| Compte désactivé ou rétrogradé | Le compte est revérifié en base toutes les 60 secondes : un compte désactivé est déconnecté, un administrateur rétrogradé perd ses droits, sans attendre la fin de sa session |
| Accès aux données d'un autre utilisateur | Chaque requête est filtrée par propriétaire ; un identifiant inexistant ou étranger donne la même réponse (404) |
| Page d'administration | Réservée au rôle administrateur |
| Fuite d'informations | Pages d'erreur neutres avec numéro d'incident ; aucun détail technique affiché ; `/WEB-INF` inaccessible |
| Secrets dans le code ou sur GitHub | Mot de passe de la base généré à l'installation, rangé hors du dépôt (`/etc/todoplan/db.password` en 600, `/etc/tomcat10/Catalina/localhost/todoplan.xml` en 640). `.gitignore` exclut `.env`, clés, mots de passe, sauvegardes. Voir « Protection contre les fuites » ci-dessous |
| Mot de passe de la base | **Mode coffre-fort facultatif** (`vault-enable.sh`) : mot de passe dans OpenBao, accès enregistrés dans son journal d'audit, compte limité à ce secret en lecture seule et utilisable depuis la machine locale seulement, fichier de contexte écrit par un agent (640, `root:tomcat`). L'activation est **vérifiée** (fichier, droits, mot de passe, application) avec retour arrière automatique |
| Secret visible dans la liste des processus | Les scripts ne mettent jamais un mot de passe ou une empreinte dans une commande (`ps` les montrerait à tous) : tout passe par l'entrée standard ou des fichiers protégés |
| Sauvegarde lisible par tous | `scripts/backup.sh` : dossier en 700, fichiers en 600, sauvegarde incomplète supprimée |
| Compte de base de données compromis | Droits limités à la lecture et à l'écriture (pas de suppression de table) |
| Réglages piégés | Couleurs au format `#rrggbb` strict, polices en liste fermée, nombres bornés ; rien n'est enregistré si une valeur est invalide |
| Images piégées (logo, icône) | Format vérifié sur le contenu du fichier (PNG, JPEG, GIF, WebP, ICO), SVG refusé, 512 Ko maximum |
| Journaux falsifiés | Les valeurs saisies par l'utilisateur sont nettoyées avant d'être écrites dans les journaux |
| Fichier d'agenda piégé | Les titres sont échappés dans le fichier `.ics` : ils ne peuvent pas y ajouter d'éléments |
| Remplissage de la base | Nombre maximal de projets, de tâches et d'étapes par utilisateur (réglable) |
| Ressources lues par un autre site | En-tête `Cross-Origin-Resource-Policy: same-origin` sur toutes les réponses |

## Limites connues

- En mode coffre-fort, le fichier de contexte Tomcat contient toujours le mot de passe **en clair sur le disque** (640, `root:tomcat`) ; un attaquant qui a les droits root sur le serveur peut le lire. Le coffre ne protège pas contre cela (voir `openbao-debian/docs/SECURITE.md`).
- Le changement d'un mot de passe reste en deux temps (coffre, puis PostgreSQL).

- Le blocage après échecs de connexion est gardé en mémoire : il est remis à zéro au redémarrage et ne fonctionne que pour une seule instance Tomcat.
- Le mot de passe de la base doit aussi être lisible par Tomcat (fichier de contexte en 640, groupe `tomcat`) : toute autre application hébergée dans le même Tomcat pourrait le lire. Hébergez todoPlan dans son propre Tomcat si vous y mettez des applications tierces.
- Un compte désactivé ou rétrogradé conserve ses droits jusqu'à 60 secondes (délai de revérification).
- Pas d'authentification à deux facteurs, pas de changement de mot de passe par l'utilisateur ni de récupération par e-mail (les mots de passe se réinitialisent avec `scripts/create-user.sh`).
- Les réglages sont rechargés au plus toutes les 60 secondes : avec plusieurs instances Tomcat, un changement peut mettre une minute à se propager.
- La sécurité du transport dépend du HTTPS : voir [INSTALLATION.md](INSTALLATION.md).

## Protection contre les fuites de secrets

| Protection | Rôle |
|---|---|
| `.gitignore` | Exclut `.env`, `*.password`, `todoplan.xml` (contexte Tomcat généré), clés (`*.pem`, `*.key`, `*.p12`, `*.jks`, `id_*`), sauvegardes (`*.sql.gz`, `*.dump`) |
| `.env.example` | Modèle sans secret, seul fichier de ce type suivi par git |
| `scripts/check-secrets.sh` | Cherche dans git des fichiers interdits et des secrets (clés privées, jetons GitHub, clés AWS, jetons Slack, mots de passe en clair, identifiants dans une adresse). N'affiche jamais la valeur trouvée |
| `.githooks/pre-commit` | Lance ce contrôle avant chaque commit et bloque le commit si un secret est détecté. Activation : `git config core.hooksPath .githooks` |
| `scripts/github-setup.sh` | Active le hook et contrôle **tout l'historique** avant le premier envoi sur GitHub ; envoi annulé si un secret est trouvé |

```bash
./scripts/check-secrets.sh            # modifications en attente de commit
./scripts/check-secrets.sh --all      # tous les fichiers suivis
./scripts/check-secrets.sh --history  # tout l'historique
```

Ce contrôle est un filet de sécurité, pas une garantie : il repère les formes courantes de secrets. Activez aussi, sur GitHub, dans
**Settings > Code security** : *Secret scanning* et *Push protection* (GitHub refuse alors lui-même l'envoi d'un jeton connu).

**Si un secret a déjà été envoyé sur GitHub**, considérez-le comme public, même si vous le supprimez ensuite : changez-le tout de suite
(nouveau mot de passe de base : supprimez `/etc/todoplan/db.password` puis relancez `sudo ./scripts/install.sh` ; jeton GitHub : révoquez-le),
puis nettoyez l'historique.

## Signaler une faille

N'écrivez pas la faille dans une « issue » publique : tout le monde pourrait la lire avant qu'elle soit corrigée.

Sur GitHub, ouvrez l'onglet **Security** du dépôt puis **Report a vulnerability** (signalement privé).
Décrivez ce que vous avez observé, comment le reproduire, et la version concernée (visible en bas de chaque page).
