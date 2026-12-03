#!/bin/sh
# Baixa o driver oficial do MongoDB para Java (Maven Central) para a pasta lib/
VERSAO=5.2.1
mkdir -p lib
for ARTEFATO in bson bson-record-codec mongodb-driver-core mongodb-driver-sync; do
  echo "Baixando $ARTEFATO-$VERSAO.jar..."
  curl -fsSL -o "lib/$ARTEFATO-$VERSAO.jar" \
    "https://repo1.maven.org/maven2/org/mongodb/$ARTEFATO/$VERSAO/$ARTEFATO-$VERSAO.jar" || exit 1
done
echo "Dependências baixadas em lib/"
