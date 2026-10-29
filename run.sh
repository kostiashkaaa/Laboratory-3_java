#!/usr/bin/env bash
# Сборка и запуск без Maven/Gradle.
#   ./run.sh            — GUI
#   ./run.sh console    — текстовый режим (доп. аргументы передаются в Main, напр. --size 6 --seed 42 / --book)
#   ./run.sh test       — самопроверка
set -euo pipefail
cd "$(dirname "$0")"

rm -rf out/build
mkdir -p out/build
javac -encoding UTF-8 -d out/build $(find src test -name "*.java")

mode="${1:-gui}"
[[ $# -gt 0 ]] && shift
case "$mode" in
  gui)     java -cp out/build ru.spbstu.wumpus.Main ;;
  console) java -cp out/build ru.spbstu.wumpus.Main --console "$@" ;;
  test)    java -cp out/build ru.spbstu.wumpus.WumpusSelfTest ;;
  *)       echo "Неизвестный режим: $mode (gui | console | test)"; exit 1 ;;
esac
