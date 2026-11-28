# Testing and QA

## Estado actual

No existe ningún test en el repo (`app/src/test` y `app/src/androidTest` no existen) y no hay
dependencias de testing en `app/build.gradle.kts`. La verificación hasta ahora es compilación +
prueba manual en dispositivo.

## QA manual por ADB (receta usada y verificada)

```bash
export MSYS_NO_PATHCONV=1          # Git Bash en Windows
D=<serial>
./r -Device $D

# Volcar la UI y leer textos/bounds
adb -s $D shell uiautomator dump /sdcard/ui.xml
adb -s $D pull /sdcard/ui.xml /tmp/ui.xml
python - <<'EOF'
import xml.etree.ElementTree as ET
for n in ET.parse('/tmp/ui.xml').iter('node'):
    if n.get('text'): print(repr(n.get('text')), n.get('bounds'))
EOF

# Tocar un botón por el centro de sus bounds
adb -s $D shell input tap <x> <y>

# Dibujar la máscara
adb -s $D shell input swipe 500 1200 800 1250 400

# Comprobar que no hubo crash
adb -s $D logcat -d -b crash | tail -20
adb -s $D shell pidof com.tuapp.imageeditor
```

Para verificar que una operación **cambió** la imagen sin revisar visualmente, compara hashes de
pantalla antes/después:

```bash
cap() { adb -s $D shell screencap -p /sdcard/s.png >/dev/null; adb -s $D pull /sdcard/s.png "$1" >/dev/null; }
cap /tmp/before.png; adb -s $D shell input tap <x> <y>; sleep 8; cap /tmp/after.png
md5sum /tmp/before.png /tmp/after.png
```

Flujo completo esperado (probado el 28/11/2026):
elegir foto → aparece imagen y se habilitan 4 botones → OCR abre diálogo con texto →
Mejorar color cambia la imagen → Escalar x4 termina en <10 s → Borrar objeto permite pintar,
"Aplicar borrado" se habilita con trazos y el resultado cambia.

## Tests que se deberían añadir

### Unitarios JVM (`app/src/test`) — sin Android

Lógica pura extraíble: LUT de contraste, escalas de balance de blancos, mapeo de coordenadas de
la máscara, cálculo de bloques del tiling. Requiere extraer esas funciones a helpers puros.

Dependencias:

```kotlin
testImplementation("junit:junit:4.13.2")
```

### Instrumentados (`app/src/androidTest`) — requieren dispositivo

Los modelos y `Bitmap` necesitan Android. Útil para:
- `Upscaler`: salida = `(w*4) x (h*4)` y no lanza excepción.
- `MagicEraser`: con máscara vacía el resultado debe ser igual al original.
- `ImageRepository.loadBitmap`: respeta el límite de 2048.

Dependencias:

```kotlin
androidTestImplementation("androidx.test.ext:junit:1.2.1")
androidTestImplementation("androidx.test:runner:1.6.2")
```

y `testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"` en `defaultConfig`.

```bash
./gradlew connectedDebugAndroidTest
```

## Requisitos antes de dar por bueno un cambio

1. `./gradlew.bat assembleDebug` en `BUILD SUCCESSFUL`.
2. Instalar con `./r -Device <serial>`.
3. `logcat -b crash` vacío y proceso vivo.
4. Si toca UI: comprobar con `uiautomator dump` que los textos/botones aparecen y responden.
