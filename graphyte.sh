#!/bin/bash
cd "$(dirname "$(readlink -f "$0")")" || exit 1

programa=target/graphyte.jar
if [ ! -f "$programa" ] || [ -n "$(find src recursos pom.xml -newer "$programa" -print -quit)" ]; then
    mvn -q package -DskipTests || exit 1
fi

export _JAVA_AWT_WM_NONREPARENTING=1
exec java -jar "$programa" --janela
