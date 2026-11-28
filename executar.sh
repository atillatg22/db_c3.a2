#!/usr/bin/env bash
# Baixa o driver JDBC (se preciso), compila e executa o sistema. Rode da raiz do projeto.
set -e
cd "$(dirname "$0")"

DRIVER="lib/postgresql-42.7.4.jar"
if [ ! -f "$DRIVER" ]; then
    echo "Baixando o driver JDBC do PostgreSQL..."
    mkdir -p lib
    curl -fL -o "$DRIVER" https://repo1.maven.org/maven2/org/postgresql/postgresql/42.7.4/postgresql-42.7.4.jar
fi

if [ ! -f config.local.properties ]; then
    echo "Arquivo config.local.properties nao encontrado."
    echo "Copie o config.exemplo.properties para config.local.properties e preencha os dados do banco."
    exit 1
fi

mkdir -p bin
javac -encoding UTF-8 -d bin -cp "$DRIVER" $(find src -name "*.java")
java -cp "bin:$DRIVER" principal.Principal
