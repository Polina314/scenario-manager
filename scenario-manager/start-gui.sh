#!/bin/sh
set -eu
cd "$(dirname "$0")"
exec java --module-path lib/linux --add-modules javafx.controls -cp scenario-manager.jar quest.GuiMain
