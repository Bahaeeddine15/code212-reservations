#!/bin/sh
# Applique une étape des TP dans les sources et l'ajoute à l'index Git. Usage : sh demo/etape.sh ETAPE
set -eu
cd "$(dirname "$0")/.."
f=demo/fichiers; main=src/main/java/ma/uca/code212; test=src/test/java/ma/uca/code212
case "${1:-}" in
regression)   # TP 1, 2 et 3 : deux créneaux adjacents deviennent un conflit
    sed -i 's/&& debut.isBefore(autre.fin())/\&\& !debut.isAfter(autre.fin())/' $main/Reservation.java ;;
pipeline)     # TP 2 : Jenkinsfile complet et JaCoCo
    cp $f/Jenkinsfile Jenkinsfile; cp $f/pom.xml pom.xml ;;
methode)      # TP 2 : listerParMateriel, sans test
    cp $f/ServiceReservations.java $main/ ;;
tests)        # TP 2 : tests de listerParMateriel
    cp $f/ReservationsParMaterielTest.java $test/ ;;
sonar-code)   # TP 4 : nouveau code sans test
    cp $f/StatistiquesReservations.java $main/ ;;
sonar-tests)  # TP 4 : tests manquants
    cp $f/StatistiquesReservationsTest.java $test/ ;;
*) echo "Usage : sh demo/etape.sh regression|pipeline|methode|tests|sonar-code|sonar-tests" >&2; exit 2 ;;
esac
git add -A
git status --short
