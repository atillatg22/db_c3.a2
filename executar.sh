#!/usr/bin/env bash
# Baixa os drivers (se preciso), compila e executa o sistema. Rode da raiz do projeto.
# Uso: ./executar.sh                                  -> roda o sistema (principal.Principal)
#      ./executar.sh teste.TesteConexao               -> roda outra classe com main
#      ./executar.sh migracao.CriarColecoes --exemplo -> argumentos depois da classe vao para o main
#      JAVA_OPTS=-Dmongo.banco=biblioteca_teste ./executar.sh ...  -> troca o banco sem editar o config
set -e
cd "$(dirname "$0")"

MAVEN="https://repo1.maven.org/maven2/org"
MONGO_VERSAO="5.14.0"   # compativel com MongoDB 4.4 (tabela oficial do driver Java)
ORACLE_VERSAO="21.15.0.0"   # usado so pelo script de migracao (origem padrao)
PG_VERSAO="42.7.4"      # usado so pelo script de migracao com --postgres

# Cada linha: arquivo em lib/ e URL de download.
JARS="
bson-$MONGO_VERSAO.jar $MAVEN/mongodb/bson/$MONGO_VERSAO/bson-$MONGO_VERSAO.jar
mongodb-driver-core-$MONGO_VERSAO.jar $MAVEN/mongodb/mongodb-driver-core/$MONGO_VERSAO/mongodb-driver-core-$MONGO_VERSAO.jar
mongodb-driver-sync-$MONGO_VERSAO.jar $MAVEN/mongodb/mongodb-driver-sync/$MONGO_VERSAO/mongodb-driver-sync-$MONGO_VERSAO.jar
postgresql-$PG_VERSAO.jar $MAVEN/postgresql/postgresql/$PG_VERSAO/postgresql-$PG_VERSAO.jar
ojdbc11-$ORACLE_VERSAO.jar https://repo1.maven.org/maven2/com/oracle/database/jdbc/ojdbc11/$ORACLE_VERSAO/ojdbc11-$ORACLE_VERSAO.jar
"

mkdir -p lib
echo "$JARS" | while read -r arquivo url; do
    if [ -n "$arquivo" ] && [ ! -f "lib/$arquivo" ]; then
        echo "Baixando $arquivo..."
        curl -fL -o "lib/$arquivo" "$url"
    fi
done

if [ ! -f config.local.properties ]; then
    echo "Arquivo config.local.properties nao encontrado."
    echo "Copie o config.exemplo.properties para config.local.properties e preencha os dados do banco."
    exit 1
fi

# --release 11: gera bytecode para Java 11, mesmo compilando com um JDK mais novo.
mkdir -p bin
javac --release 11 -encoding UTF-8 -d bin -cp "lib/*" $(find src -name "*.java")
# JAVA_OPTS fica sem aspas de proposito: pode ter mais de uma opcao separada por espaco.
java $JAVA_OPTS -cp "bin:lib/*" "${1:-principal.Principal}" "${@:2}"
