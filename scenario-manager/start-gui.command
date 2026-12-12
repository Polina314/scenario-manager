#!/bin/sh
set -eu
cd "$(dirname "$0")"

java_cmd=java
if java_home=$(/usr/libexec/java_home -F -v '21+' 2>/dev/null); then
    java_cmd="$java_home/bin/java"
fi

if ! properties=$("$java_cmd" -XshowSettings:properties -version 2>&1); then
    printf '%s\n' 'Для запуска нужен JDK 21 или новее. Установите его и откройте этот файл снова.' >&2
    exit 1
fi

get_property() {
    printf '%s\n' "$properties" | awk -v key="$1" '$1 == key && $2 == "=" {print $3; exit}'
}

version=$(get_property java.specification.version)
case "$version" in
    ''|*[!0-9]*)
        printf '%s\n' 'Для запуска нужен JDK 21 или новее.' >&2
        exit 1 ;;
esac
if [ "$version" -lt 21 ]; then
    printf 'Для запуска нужен JDK 21 или новее. Найдена Java %s.\n' "$version" >&2
    exit 1
fi

case "$(get_property os.arch)" in
    aarch64|arm64) module_dir=lib/mac-aarch64 ;;
    x86_64|amd64) module_dir=lib/mac ;;
    *) printf '%s\n' 'Поддерживаются Mac на Apple Silicon и Intel.' >&2
       exit 1 ;;
esac

exec "$java_cmd" --module-path "$module_dir" --add-modules javafx.controls -cp scenario-manager.jar quest.GuiMain
