#!/bin/sh
# TP 6 : livrer.sh JAR SHA256 PORT. Contrôle l'empreinte, lance le JAR, vérifie /health, arrête toujours le processus.
set -eu
jar=${1:?jar}; attendu=${2:?sha256}; port=${3:?port}
obtenu=$(sha256sum "$jar" | cut -d' ' -f1)
if [ "$obtenu" != "$attendu" ]; then
    echo "REFUSÉ : SHA-256 $obtenu, attendu $attendu" >&2
    exit 1
fi
echo "SHA-256 vérifié : $obtenu"
if curl -s -o /dev/null "http://127.0.0.1:$port/health"; then
    echo "Le port $port est déjà utilisé" >&2
    exit 1
fi
java -jar "$jar" "$port" &
pid=$!
trap 'kill "$pid" 2>/dev/null || true; wait "$pid" 2>/dev/null || true; echo "Processus $pid arrêté"' EXIT
essai=1
while [ "$essai" -le 15 ]; do
    kill -0 "$pid" 2>/dev/null || { echo "Le JAR s'est arrêté au démarrage" >&2; exit 1; }
    reponse=$(curl -s -w ' %{http_code}' "http://127.0.0.1:$port/health" | tr -d '\n' || true)
    if [ "$reponse" = "ok 200" ]; then
        echo "GET /health : HTTP 200, contenu ok (essai $essai)"
        exit 0
    fi
    essai=$((essai + 1)); sleep 1
done
echo "ÉCHEC : /health ne répond pas correctement après 15 essais" >&2
exit 1
