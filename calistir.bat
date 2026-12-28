@echo off
REM Kaynak kodu derler ve uygulamayi baslatir
REM (Goreli yollar kullanilir; klasor yolunda bosluk olsa da calisir)
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
javac -encoding UTF-8 -d out -cp lib\postgresql-42.7.2.jar src\arackiralama\*.java src\arackiralama\arayuz\*.java src\arackiralama\dao\*.java src\arackiralama\model\*.java src\arackiralama\veritabani\*.java
if errorlevel 1 goto hata
java -Dfile.encoding=UTF-8 -cp "out;lib\postgresql-42.7.2.jar" arackiralama.Main
goto son
:hata
echo Derleme hatasi! JDK 17 veya uzeri kurulu mu? (javac -version)
pause
:son
