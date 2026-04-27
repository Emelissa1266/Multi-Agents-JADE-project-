@echo off
REM ============================================================
REM  run.bat — Compilation et lancement de l'enchère JADE
REM  Usage : run.bat
REM ============================================================

set JADE_JAR=lib\jade.jar

if not exist %JADE_JAR% (
    echo [ERREUR] jade.jar introuvable dans .\lib\
    echo    Telechargez JADE depuis https://jade.tilab.com/
    echo    Placez jade.jar dans le dossier lib\
    pause
    exit /b 1
)

echo === Compilation ===
if not exist bin mkdir bin
javac -cp "%JADE_JAR%" -d bin src\auction\*.java

if errorlevel 1 (
    echo [ERREUR] Echec de la compilation
    pause
    exit /b 1
)
echo [OK] Compilation reussie

echo.
echo === Lancement de l'enchere ===
java -cp "bin;%JADE_JAR%" auction.AuctionLauncher
pause
