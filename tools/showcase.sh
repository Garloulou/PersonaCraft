#!/usr/bin/env bash
# Lance les deux parties du banc d'essai en parallèle et résume les résultats.
cd "$(dirname "$0")/.." || exit 1
mkdir -p run; rm -rf run/showcase-*/screenshots
timeout 180 bash gradlew runShowcaseCombat runShowcaseProgress --parallel --continue > run/showcase.log 2>&1
code=$?
grep -E '\[SHOWCASE\]|error:|went wrong|Exception|Caused by' run/showcase.log | sed 's/.*\[SHOWCASE\]/[SHOWCASE]/' | head -80
[ "$(grep -c 'TERMINE, échecs : 0' run/showcase.log)" = 2 ] && echo "SHOWCASE OK" || { echo "SHOWCASE EN ECHEC (gradle $code)"; exit 1; }
