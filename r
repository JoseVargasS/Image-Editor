#!/usr/bin/env bash
# Compila, instala y abre la app en el dispositivo indicado.
# Uso: ./r [-Device <serial|ip:puerto>]
set -euo pipefail

APP_ID="com.tuapp.imageeditor"
ACTIVITY=".MainActivity"
DEVICE=""

usage() {
    echo "Uso: ./r [-Device <serial|ip:puerto>]"
    echo
    echo "  -Device, --device, -d   Serial del dispositivo (ej: 192.168.18.4:44033)."
    echo "                          Si se omite, se autodetecta el primer dispositivo ADB."
}

while [[ $# -gt 0 ]]; do
    case "$1" in
        -Device|--device|-d)
            [[ $# -ge 2 ]] || { echo "Falta el valor de $1"; usage; exit 1; }
            DEVICE="$2"
            shift 2
            ;;
        -h|--help)
            usage
            exit 0
            ;;
        *)
            echo "Opción desconocida: $1"
            usage
            exit 1
            ;;
    esac
done

cd "$(dirname "$0")"

if [[ -z "$DEVICE" ]]; then
    # Preferir conexiones de red (host:puerto); si no, el primer device disponible.
    DEVICE="$(adb devices | awk 'NR > 1 && $2 == "device" { print $1 }' | grep -E ':[0-9]+$' | head -n 1 || true)"
    if [[ -z "$DEVICE" ]]; then
        DEVICE="$(adb devices | awk 'NR > 1 && $2 == "device" { print $1 }' | head -n 1 || true)"
    fi
fi

if [[ -z "$DEVICE" ]]; then
    echo "ERROR: no hay ningún dispositivo ADB conectado."
    echo "Conéctalo con: adb connect <ip>:<puerto>"
    exit 1
fi

echo "==> Dispositivo: $DEVICE"

if [[ -x ./gradlew ]]; then
    ./gradlew assembleDebug
else
    ./gradlew.bat assembleDebug
fi

APK="app/build/outputs/apk/debug/app-debug.apk"
[[ -f "$APK" ]] || { echo "ERROR: no se generó $APK"; exit 1; }

echo "==> Instalando $APK"
adb -s "$DEVICE" install -r "$APK"

echo "==> Abriendo $APP_ID"
adb -s "$DEVICE" shell am start -n "$APP_ID/$ACTIVITY"
