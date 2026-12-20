# Tests unitaires

J’ai travaillé sur les deux applications du sujet, la [caisse automatique](checkout/README.md) et le [parking](parking/README.md).

Pour chaque bug, j’ai d’abord écrit un test qui reproduit le problème. Une fois que j’ai vu le test échouer, j’ai corrigé le code et relancé les tests. Dans l’historique Git, les commits `BUG:` correspondent aux tests et les commits `FIX:` aux corrections.

Par exemple, sur la caisse, j’avais remarqué qu’un paiement refusé ajoutait quand même des points de fidélité. Pour le vérifier, j’ai utilisé Mockito pour faire refuser la carte, puis l’accepter au deuxième essai. Comme ça, je pouvais vérifier le nombre de points après chaque tentative.

## Comment lancer les projets

J’ai utilisé Java 21 et Maven. Il faut ouvrir un terminal dans `checkout` ou `parking` selon le projet.

- `mvn test` lance les tests unitaires.
- `mvn javafx:run` ouvre l’application.
- `mvn test-compile org.pitest:pitest-maven:mutationCoverage` lance les tests de mutation avec PIT.

Le rapport de couverture se trouve dans `target/site/jacoco/index.html` et celui de PIT dans `target/pit-reports/index.html`.

## Résultats

Les 66 tests unitaires de la caisse et les 37 du parking passent. J’ai aussi ajouté un test à part pour vérifier que le bouton « Client suivant » reste accessible quand le ticket est très long.

<details>
<summary>Consigne d’origine du cours</summary>

# Tests unitaires : deux projets à tester

Deux applications JavaFX qui fonctionnent… à peu près. Elles n'ont **aucun test**, et chacune cache des bugs. Votre mission, sur **les deux projets** : écrire les tests qui prouvent chaque bug, puis le corriger.

| Projet | Ce que c'est | Bugs | Sujet |
| --- | --- | --- | --- |
| [Caisse automatique](checkout/) | La caisse libre-service d'un supermarché : scan, balance, promotions, coupons, carte fidélité, paiement | **24** | [checkout/README.md](checkout/README.md) |
| [Parking](parking/) | Un parking à barrières : tickets, tarif jour/nuit, plafond journalier, caisse, sortie | **19** | [parking/README.md](parking/README.md) |

<p align="center">
  <img src="checkout/screenshot.png" width="49%" alt="Caisse automatique">
  <img src="parking/screenshot.png" width="49%" alt="Parking">
</p>

## Démarrage

Prérequis : Java 21, Maven 3.9, Git, un IDE (IntelliJ IDEA, VS Code ou Eclipse).

```
git clone <url de ce dépôt>
cd unittesting/checkout      # ou unittesting/parking
mvn javafx:run             # lance l'application
mvn test                   # lance les tests
```

Chaque dossier est un projet Maven indépendant : ouvrez-le tel quel dans votre IDE.

## La méthode

> **Règle d'or : pas de correction sans test rouge.**
> Pour chaque bug : 1) écrivez un test qui échoue, commit `BUG: …` ; 2) corrigez, le test passe, commit `FIX: …`.

Le sujet de chaque projet contient un **cahier des charges** : c'est lui qui dit ce que le code doit faire. Les bugs se trouvent en le comparant au comportement réel, test après test.

Vous aurez besoin de :

- **JUnit 5**, y compris les **tests paramétrés** (`@ParameterizedTest`, `@CsvSource`) ;
- **AssertJ** pour des assertions lisibles ;
- **Mockito** pour remplacer le matériel (balance, terminal de paiement, imprimante, barrières) et vérifier ce que le code lui demande ;
- une **horloge contrôlée** (`java.time.Clock`) pour tout ce qui dépend de la date ou de l'heure ;
- **JaCoCo** (couverture) et **PIT** (tests de mutation), déjà configurés dans chaque `pom.xml`.

Certains bugs se voient en cliquant dans l'application, d'autres seulement avec un test. Ne vous arrêtez pas quand l'application « a l'air de marcher » : arrêtez-vous quand tous les bugs annoncés sont prouvés et corrigés.

## Le rendu

Ce projet est à rendre au plus tard pour le <ins>__20 Décembre à 23H59__</ins>.

Vous rendez **votre propre dépôt GitHub**, pas ce dépôt-ci.

1. Sur GitHub, créez un **dépôt vide** à votre nom.
2. Dans votre clone local, remplacez le dépôt d'origine par le vôtre :

   ```
   git remote remove origin
   git remote add origin https://github.com/<votre-compte>/<votre-depot>.git
   git remote -v                  # vérifiez que origin pointe bien vers votre dépôt
   git push -u origin main
   ```

3. Travaillez normalement, puis poussez vos commits : `git push`.

Votre historique est lu en même temps que votre code : gardez les commits `BUG: …` puis `FIX: …` de la méthode ci-dessus, un couple par bug, sans les fusionner.

</details>
