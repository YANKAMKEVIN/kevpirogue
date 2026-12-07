# Pirogues du fleuve (kevpirogue)

Course de pirogues sur un fleuve d'Afrique de l'Ouest, de la famille des jeux de petits chevaux. Chaque
camp (étoile, lune, poisson, losange) a ses pirogues au village ; on lance le dé, on pagaie autour de
l'île, puis on remonte son chenal jusqu'à l'arrivée, au chiffre exact. Le premier camp qui ramène
toutes ses pirogues gagne. Bouba, le lamantin au bob en wax, siffle le départ.

**Android** : [télécharger la dernière version](https://github.com/YANKAMKEVIN/kevpirogue/releases/latest/download/kevpirogue.apk)

## Le parti pris

Les jeux de dés sur mobile sont souvent bruyants, injustes en apparence et pleins de publicité.
Celui-ci est aussi soigné et plus honnête :

- aucune publicité, aucun achat, pas de vies, pas d'attente, pas de compte, pas de connexion ;
- le dé est vraiment reproductible : chaque course a son numéro (graine Mulberry32), affiché en pause
  et en fin de course ; le même numéro redonne exactement les mêmes dés, quoi qu'on joue. Le journal des
  dés montre tous les lancers de la course et le carnet compte chaque face depuis toujours ;
- l'indice est gratuit et sans limite : il montre la pirogue à jouer et dit pourquoi (prendre, se mettre
  à l'abri sur un ponton, sortir sur un 6, rentrer au chiffre exact…) ;
- un geste impossible est expliqué, jamais puni ; un échec se rejoue d'un toucher ;
- la couleur n'est jamais seule : chaque camp a son emblème, et la palette est vérifiée pour les trois
  daltonismes.

Contenu : 60 défis en 6 étapes du fleuve (le premier se gagne d'un lancer, main fantôme à l'appui), puis
des défis sans fin. Les règles arrivent une à une et sont annoncées à l'avance : sortie sur un 6 (défi 11),
prises (21), pontons qui abritent (31), relance sur un 6 (41). Un coffre et un tampon toutes les 10
victoires (avec un nouveau motif de coque), 8 titres de victoire, une course du jour qui fait grandir une
série. En course libre : 1 à 3 adversaires au caractère marqué (Yaya qui pagaie au petit bonheur, Fatou
la pressée, Tonton Sékou le prudent, Mami Adjoa la redoutable), 2 ou 4 pirogues par camp, ou à deux sur
le même téléphone. Toutes les courses sont sauvegardées et reprennent là où elles en étaient.

## Architecture

Kotlin Multiplatform et Compose Multiplatform : une seule base de code pour Android et iOS.

| Module | Rôle |
| --- | --- |
| `kit:core` | Socle réutilisable, Kotlin pur : hasard reproductible, sauvegarde versionnée, pile d'écrans |
| `kit:ui` | Socle réutilisable, Compose : vibrations, sons, stockage, retour, veille |
| `core` | Le jeu en Kotlin pur : règles, dé, adversaires, conseiller, campagne, sauvegarde, scène animée, déroulé d'une course |
| `composeApp` | Le jeu à l'écran : ViewModels, navigation, interface Compose partagée |
| `androidApp` | Coquille Android |
| `iosApp` | Coquille iOS (projet Xcode généré par XcodeGen) |

Les règles ne connaissent ni l'écran ni l'horloge. La scène (`core/scene`) est une frise chronologique
en Kotlin pur que l'écran lit à chaque image : le fleuve ne redessine que pendant une animation.
Le dé ne dépendant que de la graine, chaque défi est un casse-tête à information parfaite : tous sont
vérifiés gagnables par le conseiller dans les tests, et la difficulté est réglée par la part de
victoires d'un joueur naïf.

## Commandes

```bash
./gradlew ktlintCheck detekt                       # style et analyse
./gradlew :kit:core:jvmTest :core:jvmTest          # moteur (règles, dé, adversaires, campagne, sauvegarde, scène)
./gradlew :core:koverVerify                        # couverture du moteur (90 % au moins)
./gradlew :composeApp:desktopTest                  # présentation, palette, parcours d'interface complet
./gradlew :composeApp:run                          # le jeu dans une fenêtre de bureau
./gradlew :androidApp:assembleDebug                # APK de développement
python3 outils/sons.py                             # régénère la banque de sons (synthèse, déterministe)
python3 outils/icone.py                            # régénère icônes (et variante de saison) et écrans de démarrage
```

Sans SDK Android, seuls `kit:core` et `core` sont inclus : ils se compilent et se testent partout.

## Qualité

La CI bloque sur : ktlint, detekt, tests du moteur avec couverture, tests de présentation, parcours
d'interface complet sur bureau, APK signé et contrôlé (paquet, version, aucune permission réseau),
parcours instrumenté sur émulateur Android avec captures, puis compilation et démarrage sur simulateur
iPhone. Les contrôles d'ergonomie sont automatisés : un seul écran avant de jouer, premier geste en
moins de dix secondes, bouton principal sous le pouce, cibles d'au moins 44 dp, contraste des textes,
simulation des daltonismes.

Captures d'écran sans téléphone : `ScreenCapturesTest` (bureau) rend l'accueil, les menus, une course,
la pause, le journal et la victoire en téléphone debout (390 × 844 dp, densité 2), couché et sur
ordinateur, dans `composeApp/build/reports/captures`. Quand seuls les journaux de la CI sont lisibles,
lancer le travail « Captures dans le journal » (CI lancée à la main avec `captures` = vrai ; les autres
travaux ne partent pas), puis reconstruire les images :

```bash
gh api -X POST repos/yankamkevin/kevpirogue/actions/workflows/ci.yml/dispatches -f ref=<branche> -F 'inputs[captures]=true'
gh api repos/yankamkevin/kevpirogue/actions/jobs/<id>/logs > journal.txt
python3 outils/captures-du-journal.py journal.txt captures/
```

La version est dans le fichier `VERSION`. Pour signer l'APK avec la clé de Kevin, ajouter les secrets
`ANDROID_KEYSTORE_BASE64` et `ANDROID_KEYSTORE_PASSWORD` au dépôt ; sans eux, l'APK est signé avec une
clé de debug.

## Crédits

Polices Fredoka et Nunito (SIL Open Font License). Sons, musique, icône et illustrations créés pour
le jeu, par synthèse et dessin en code.
