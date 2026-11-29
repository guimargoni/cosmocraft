@echo off
title Cosmocraft
rem Abre o Minecraft com o mod Cosmocraft (modo de desenvolvimento).
rem Basta dar dois cliques neste arquivo. A primeira vez pode demorar alguns minutos.
cd /d "%~dp0"
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo Abrindo o Cosmocraft... (nao feche esta janela enquanto joga)
call gradlew.bat runClient
if errorlevel 1 (
    echo.
    echo Algo deu errado ao abrir o jogo. Tire um print desta janela e mande para o Claude.
    pause
)
