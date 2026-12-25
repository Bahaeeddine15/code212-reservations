# TP Jenkins 1 à 6 · Guide d'exécution

Projet du kit « Réservations », non modifié au départ : les TP l'enrichissent étape par étape avec `demo/etape.sh`.
Le labo (Jenkins, SonarQube) est celui de `code212-projets`, à installer d'abord avec l'étape 0 de son `GUIDE.md`.
Pour les TP seuls, le cluster Kubernetes est inutile : ne pas lancer `creer-cluster`.

Commandes `sh` et `git` dans **Git Bash**, à la racine de ce dépôt ; commandes `docker` dans **PowerShell**, à la racine de
`code212-projets`. Chaque compte rendu indique le **SHA**, le **numéro de build** et le **nom du job**.

Pousser le projet dans `code212-reservations`, branche `main`, avant de commencer.
Raccourci utilisé plus bas : « annuler » signifie `git revert --no-edit HEAD && git push`.

## TP 1 : créer et diagnostiquer un pipeline

Le job `reservations-ci` est déjà déclaré. Ouvrir sa configuration et capturer : *Pipeline script from SCM*, Git, `*/main`, `Jenkinsfile`.

1. **Build vert** : noter le SHA et la ligne `Tests run: 8`.
2. **Build rouge** : `sh demo/etape.sh regression && git commit -m "TP1 : régression" && git push`, puis lancer.
   Le test `creneauxAdjacentsSontAutorises` échoue avec « Créneau déjà occupé ».
3. **Build vert** : annuler, puis relancer.

Explication : un créneau est l'intervalle [début, fin[. Une réservation de 10 h à 11 h peut suivre celle de 9 h à 10 h. En incluant
l'égalité, l'instant commun de 10 h devient un conflit. C'est le second `reserver` du test qui lève l'exception.

## TP 2 : tests et couverture

1. `sh demo/etape.sh pipeline && git commit -m "TP2 : JUnit et JaCoCo" && git push`, lancer. C'est la **mesure de référence**.
2. Refaire la régression du TP 1 : le détail du test est visible dans Jenkins malgré l'échec de Maven. Annuler, relancer.
3. `sh demo/etape.sh methode && git commit -m "TP2 : listerParMateriel" && git push`.
   Lancer avec `SEUIL_LIGNES` = 40 : **le seuil bloque**. Relancer avec 30 pour obtenir la mesure « avant ».
4. `sh demo/etape.sh tests && git commit -m "TP2 : tests" && git push`, lancer avec 40 : **vert**, mesure « après ».

Valeurs mesurées pendant la préparation (JaCoCo 0.8.11, hors Jenkins). Reporter dans le compte rendu **celles de votre Jenkins** :

| Étape | Lignes | Branches |
|---|---|---|
| Référence | 25/62, 40,3 % | 16/26, 61,5 % |
| Méthode sans test | 25/67, 37,3 % | 16/30, 53,3 % |
| Méthode testée | 30/67, 44,8 % | 20/30, 66,7 % |

Une ligne est couverte si elle est exécutée ; une branche, si chaque issue d'une condition est prise. La couverture reste basse car
`Application` (serveur HTTP) n'a pas de test. D'où le seuil courant de 30 % : il évite une chute sans prétendre à une bonne couverture.

## TP 3 : vérifier une pull request

1. Jenkins, **New Item**, `reservations-pr`, *Multibranch Pipeline*. Branch Sources : **GitHub**, identifiant `github-config`, URL du dépôt.
   Garder la découverte des branches et des PR du dépôt. Enregistrer : l'indexation trouve `main`.
   Le build de `main` attend une approbation (TP 6) : cliquer *Abort* pour l'instant.
2. `git checkout -b tp3-regression && sh demo/etape.sh regression && git commit -m "TP3 : régression" && git push -u origin tp3-regression`,
   puis ouvrir la PR sur GitHub.
3. Jenkins étant sur `localhost`, le webhook GitHub ne peut pas l'atteindre : cliquer **Scan Repository Now**. C'est le mode prévu au point 4
   de l'énoncé ; **l'écrire dans le compte rendu**. Capturer le build PR rouge et le SHA construit. Par défaut, Jenkins construit la PR
   fusionnée avec `main` : relever les deux SHA affichés dans le journal.
4. `git revert --no-edit HEAD && git push`, nouveau scan : build vert et statut vert sur la PR.
5. Facultatif : GitHub, *Settings > Branches*, rendre le statut Jenkins obligatoire. Laisser la PR ouverte pour le TP 6, puis `git checkout main`.

## TP 4 : SonarQube et Quality Gate

1. Mémoire : arrêter le cluster s'il tourne (`docker stop code212-control-plane`), puis
   `docker compose --profile sonar --env-file labo/.env -f labo/docker-compose.yml up -d sonarqube`.
2. <http://localhost:9000> : `admin` / `admin`, changer le mot de passe. *My Account > Security* : créer un jeton de type *User Token*, le mettre dans
   `SONAR_TOKEN` de `labo/.env`, puis `docker compose --env-file labo/.env -f labo/docker-compose.yml up -d jenkins`.
3. *Administration > Configuration > Webhooks* : créer `http://jenkins:8080/sonarqube-webhook/` (avec la barre finale).
4. Job `reservations-ci`, cocher `SONAR` : première analyse, référence du projet.
5. `sh demo/etape.sh sonar-code && git commit -m "TP4 : statistiques" && git push`, lancer avec `SONAR`.
   Attendu : tests verts, **Quality Gate refusé**, *Livraison du JAR* non exécutée. Condition à relever : couverture du nouveau code (seuil 80 % par défaut).
6. `sh demo/etape.sh sonar-tests && git commit -m "TP4 : tests" && git push`, relancer : **accepté**.

Si une autre condition échoue aussi (un problème signalé, par exemple), l'indiquer. SonarQube ignore la couverture du nouveau code sous 20 lignes à couvrir ;
la classe ajoutée en compte 28. Le profil par défaut du serveur remplace ici celui de l'encadrant : le préciser.

## TP 5 : deux JDK

Job `reservations-ci`. Lancer d'abord une fois avec `DEUX_JDK` = `sequentiel` pour télécharger images et dépendances : **ne pas compter ce build**.
Puis un build `sequentiel` et un build `parallele`. Relever `java -version`, `mvn -version` et la ligne `Durée ... s` ; capturer les rapports
suffixés `jdk17` et `jdk21`. Conditions à écrire : images et dépendances en cache, même commit.
La cible reste Java 17 (`maven.compiler.release`) dans les deux cas. Les images `maven:3.9.11-eclipse-temurin-17` et `-21` remplacent celles de l'encadrant.

## TP 6 : promouvoir le JAR

Job `reservations-pr` (la condition `branch 'main'` n'existe qu'en Multibranch).

1. **Accepté** : construire `main`, cliquer *Promouvoir*. Capturer le SHA-256 archivé, le même SHA-256 vérifié avant lancement,
   `GET /health : HTTP 200, contenu ok` et `Processus ... arrêté`.
2. **Refusé** : reconstruire `main`, cliquer *Abort*, ou laisser expirer 10 minutes. *Lancement local* n'est pas exécuté.
3. **PR** : relancer le build de la PR. *Approbation* et *Lancement local* sont ignorés, sans demande à l'utilisateur.

Le port se change avec `PORT_LIVRAISON`. La cible est locale : aucun identifiant n'est nécessaire.

## Mode réellement exécuté

À compléter dans le compte rendu : déclenchement des PR par indexation manuelle, SonarQube local avec son profil par défaut, cible de livraison locale.
