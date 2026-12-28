#!/bin/sh
# Kaynak kodu derler ve uygulamayı başlatır
cd "$(dirname "$0")"
rm -rf out && mkdir -p out
javac -encoding UTF-8 -d out -cp lib/postgresql-42.7.2.jar $(find src -name "*.java") || exit 1
java -Dfile.encoding=UTF-8 -cp "out:lib/postgresql-42.7.2.jar" arackiralama.Main
