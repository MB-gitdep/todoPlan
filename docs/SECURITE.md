# Sécurité

## Protections en place

| Risque | Mesure |
|---|---|
| Vol de mots de passe | Mots de passe jamais stockés en clair : empreinte PBKDF2-HMAC-SHA256 (210 000 itérations, sel propre à chaque mot de passe) |
| Devinette de mot de passe | 5 échecs (réglable) pour une même adresse et un même identifiant bloquent la connexion 15 minutes (réglable) ; message d'erreur identique que le compte existe ou non |
| Injection SQL | Requêtes préparées partout ; statuts, priorités, couleurs et tris viennent de listes fermées |
| Injection de code dans les pages (XSS) | Tout texte affiché est échappé ; politique de sécurité du navigateur sans script ni style dans les pages ; scriptlets Java interdits dans les JSP |
| Actions forcées depuis un autre site (CSRF) | Jeton secret par session sur chaque formulaire ; cookie `SameSite=Lax` |
| Vol ou fixation de session | Cookie `HttpOnly`, nouvel identifiant à la connexion, jamais dans l'adresse, expiration après inactivité (30 minutes, réglable) |
| Accès aux données d'un autre utilisateur | Chaque requête est filtrée par propriétaire ; un identifiant inexistant ou étranger donne la même réponse (404) |
| Page d'administration | Réservée au rôle administrateur |
| Fuite d'informations | Pages d'erreur neutres avec numéro d'incident ; aucun détail technique affiché ; `/WEB-INF` inaccessible |
| Secrets dans le code | Mot de passe de la base hors du code et hors du dépôt (`/etc/tomcat10/Catalina/localhost/todoplan.xml`, droits 640) |
| Compte de base de données compromis | Droits limités à la lecture et à l'écriture (pas de suppression de table) |
| Réglages piégés | Couleurs au format `#rrggbb` strict, polices en liste fermée, nombres bornés ; rien n'est enregistré si une valeur est invalide |
| Images piégées (logo, icône) | Format vérifié sur le contenu du fichier (PNG, JPEG, GIF, WebP, ICO), SVG refusé, 512 Ko maximum |
| Journaux falsifiés | Les valeurs saisies par l'utilisateur sont nettoyées avant d'être écrites dans les journaux |
| Fichier d'agenda piégé | Les titres sont échappés dans le fichier `.ics` : ils ne peuvent pas y ajouter d'éléments |
| Remplissage de la base | Nombre maximal de projets, de tâches et d'étapes par utilisateur (réglable) |

## Limites connues

- Le blocage après échecs de connexion est gardé en mémoire : il est remis à zéro au redémarrage et ne fonctionne que pour une seule instance Tomcat.
- Un compte désactivé directement dans la base reste connecté jusqu'à l'expiration de sa session.
- Pas d'authentification à deux facteurs, pas de changement de mot de passe par l'utilisateur ni de récupération par e-mail (les mots de passe se réinitialisent avec `scripts/create-user.sh`).
- Les réglages sont rechargés au plus toutes les 60 secondes : avec plusieurs instances Tomcat, un changement peut mettre une minute à se propager.
- La sécurité du transport dépend du HTTPS : voir [INSTALLATION.md](INSTALLATION.md).

## Signaler une faille

N'écrivez pas la faille dans une « issue » publique : tout le monde pourrait la lire avant qu'elle soit corrigée.

Sur GitHub, ouvrez l'onglet **Security** du dépôt puis **Report a vulnerability** (signalement privé).
Décrivez ce que vous avez observé, comment le reproduire, et la version concernée (visible en bas de chaque page).
