# Baixa o driver oficial do MongoDB para Java (Maven Central) para a pasta lib\
$versao = "5.2.1"
New-Item -ItemType Directory -Force -Path lib | Out-Null
foreach ($artefato in @("bson", "bson-record-codec", "mongodb-driver-core", "mongodb-driver-sync")) {
    Write-Host "Baixando $artefato-$versao.jar..."
    Invoke-WebRequest -Uri "https://repo1.maven.org/maven2/org/mongodb/$artefato/$versao/$artefato-$versao.jar" `
                      -OutFile "lib\$artefato-$versao.jar"
}
Write-Host "Dependencias baixadas em lib\"
