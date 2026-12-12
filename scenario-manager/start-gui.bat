@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
java --module-path "lib\win" --add-modules javafx.controls -cp "scenario-manager.jar" quest.GuiMain
if errorlevel 1 pause
