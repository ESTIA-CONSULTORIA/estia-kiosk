# ESTIA Lock – Control seguro de dispositivos · Bloqueo de tablets Android (Expendio)

Deja la tablet usable **solo** para las apps que el administrador marque
(Soft Restaurant y Calculadora), sin restablecer el equipo.

## Cómo funciona

| Modo | Cuándo | Qué logra |
|------|--------|-----------|
| **Plan A – Device Owner** | Se activa por ADB (ver abajo) | Control real del sistema: suspende todas las apps no autorizadas, bloquea barra de estado, ajustes, instalación, USB, Bluetooth, cámara, cuentas, reset de fábrica y más. Botón Inicio siempre regresa al kiosco. |
| **Plan B – Vigilante** | Si el modelo no permite Device Owner | Servicio de accesibilidad que cierra cualquier app no autorizada y regresa al kiosco. Menos hermético. |

Toda la configuración se hace **en la propia tablet**: toque 7 veces seguidas el
título "Expendio" → PIN de administrador. No requiere internet.

## 1. Compilar

1. Abra la carpeta `EstiaKiosk` en **Android Studio** (genera el wrapper de Gradle solo).
2. `Build > Build APK(s)`. El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

## 2. Preparar cada tablet (sin borrar Soft Restaurant)

1. Ajustes > Acerca de la tablet > Información de software > toque 7 veces "Número de compilación".
2. Ajustes > Opciones de desarrollador > active **Depuración USB**.
3. **Quite temporalmente las cuentas** (Google, Samsung) en Ajustes > Cuentas.
   Android solo permite Device Owner si no hay cuentas. Los datos de Soft Restaurant no se tocan.
4. Conecte la tablet a una PC con ADB y ejecute:

```bash
adb install app-debug.apk
adb shell dpm set-device-owner com.estia.kiosk/.AdminReceiver
```

Debe responder `Success: Device owner set to package ...`.

5. Abra **ESTIA Lock**, cree el PIN, marque las apps permitidas, ajuste bloqueos/horario y pulse **Guardar y aplicar**.
6. Opcional: vuelva a agregar las cuentas (la opción "Bloquear cuentas" evita nuevas altas).

### Errores comunes
- `Not allowed to set the device owner because there are already some accounts` → quite todas las cuentas.
- `...already some users on the device` → quite usuarios secundarios y Secure Folder.
- Si sigue fallando, use el **Plan B**: ponga ESTIA Lock como app de inicio y active **ESTIA Lock – Vigilante** en Ajustes > Accesibilidad.

## 3. Uso diario del administrador
- **Guardar y aplicar**: cambia apps, bloqueos y horario al instante.
- **Modo mantenimiento (15 min)**: libera la tablet para cambiar Wi‑Fi o actualizar apps; ESTIA Lock se reactiva solo.
- **Desactivar ESTIA Lock por completo**: quita todo y deja de ser Device Owner.
- Si pierde el PIN: `adb shell dpm remove-active-admin com.estia.kiosk/.AdminReceiver` (requiere depuración USB activa; por eso conviene dejar "Bloquear depuración USB" apagado).

## 4. Instalar y probar con el Plan B (probado en Lenovo Tab M8 4.ª gen.)

Sin necesidad de ADB para el vigilante, pero sí recomendable el cable por si algo falla.

1. Copie `app-debug.apk` a la carpeta Download de la tablet e instálelo. Si **Google Play Protect** lo bloquea sin ofrecer "Instalar de todos modos", apague Play Protect solo durante la instalación y vuélvalo a encender. También sirve `adb install -r app-debug.apk`.
2. Abra **ESTIA Lock**, cree el PIN (mínimo 4 dígitos; la casilla **Mostrar PIN** permite comprobar lo escrito) y **apúntelo**: no se puede recuperar.
3. Marque las apps permitidas (por defecto Soft Restaurant y Calculadora) y pulse **Guardar y aplicar**. Si deja Inicio o Fin vacío se conserva el valor actual.
4. Si Android lo impide, en Ajustes > Apps > ESTIA Lock > ⋮ elija **Permitir ajustes restringidos**. Luego active **ESTIA Lock – Vigilante** en Ajustes > Accesibilidad.
5. Pruebe: la app permitida abre y se queda; una no permitida (Chrome, Ajustes) regresa a ESTIA Lock.

### Diagnóstico
- En la pantalla del administrador aparece **"Última app cerrada por el vigilante"** con el paquete y la hora, útil si una app permitida abre ventanas de otro paquete.
- Si el vigilante cierra apps más de 12 veces en 30 s, se **pausa solo 5 minutos** para evitar bucles.

### Emergencia con el Plan B (sin ser Device Owner)
- **PIN olvidado**: la única salida es desinstalar la app (`adb uninstall com.estia.kiosk`, con depuración USB activa) y reinstalarla; se pierde PIN y configuración. `dpm remove-active-admin` aplica solo al Plan A.
- Los APK de depuración tienen una firma distinta en cada compilación: para instalar una versión nueva hay que **desinstalar la anterior** (se pierde PIN y configuración).
- Nota técnica: el identificador del paquete sigue siendo `com.estia.kiosk`.

## Pendiente (fase 2)
- Panel web sobre Supabase para administrar varias tablets desde un solo lugar (la configuración local ya está separada en `Prefs.kt`, solo faltaría sincronizarla).
- Filtro de sitios web por DNS (con lista blanca de apps ya no hay navegador disponible, por lo que la web queda bloqueada de hecho).

## Notas
- La compilación se hace con GitHub Actions (`build-apk.yml`, artefacto `EstiaKiosk-apk`).
- El **Plan A (Device Owner)** aún no se ha probado en una tablet real; el Plan B sí, en una Lenovo Tab M8 4.ª gen.
