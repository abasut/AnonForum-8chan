#!/usr/bin/env sh
set -eu
mkdir -p out
find src -name '*.java' -print > sources.txt
javac --release 17 -encoding UTF-8 -d out @sources.txt
jar --create --file forum-server.jar --main-class Main -C out .
echo 'Сборка успешно завершена: forum-server.jar'
