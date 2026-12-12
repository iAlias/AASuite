@echo off
rem Opens Google's car simulator (Desktop Head Unit) on this PC, with the phone plugged in by USB.
chcp 65001 >nul
title AA Suite sul PC
set "SDK=%LOCALAPPDATA%\Android\Sdk"
set "ADB=%SDK%\platform-tools\adb.exe"
set "CONF=%~dp0prova-su-pc.ini"
echo.
echo  Sul telefono collegato via USB apri le impostazioni di Android Auto:
echo   1. solo la prima volta, tocca dieci volte "Versione" in fondo alla pagina;
echo   2. dal menu con i tre puntini in alto a destra avvia il server dell'unità
echo      principale ("head unit server").
echo.
echo  Aspetto il telefono...
:wait
"%ADB%" -d shell "grep -qi :149D /proc/net/tcp6 /proc/net/tcp" 2>nul && goto go
ping -n 3 127.0.0.1 >nul
goto wait
:go
"%ADB%" -d forward tcp:5277 tcp:5277
cd /d "%SDK%\extras\google\auto"
echo  Trovato. Da questa finestra puoi fingere i dati dell'auto, ad esempio:
echo    speed 20            velocità in metri al secondo (20 = 72 km/h)
echo    fuel 60             serbatoio al 60%%
echo    odometer 45210 12   contachilometri e parziale
echo.
"%SDK%\extras\google\auto\desktop-head-unit.exe" -c "%CONF%"
pause
