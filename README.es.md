<div align="center">

# DSK NavTap

### Gestos para los botones de navegación de Android.

**Toca dos veces el botón de multitarea y vuelves a tu última app. Sin root. Sin permiso de Internet. Sin anuncios.**

[🇬🇧 English](README.md) · [🇪🇸 Español](README.es.md)

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android%2011%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
[![License](https://img.shields.io/badge/License-Apache%202.0-D22128?style=for-the-badge&logo=apache&logoColor=white)](LICENSE)

![Latest release](https://img.shields.io/github/v/release/dskmusic/DSK-NavTap?label=release&color=brightgreen)
![Last commit](https://img.shields.io/github/last-commit/dskmusic/DSK-NavTap)

**[⬇️ Descargar la última APK](https://github.com/dskmusic/DSK-NavTap/releases/latest/download/DSK-NavTap.apk)**

</div>

## Para qué

Al actualizar a **HyperOS 4**, quien usa un **launcher de terceros** (Nova y otros) se queda sin la forma rápida
de saltar entre las dos últimas apps. DSK NavTap cubre ese hueco.

## Capturas

| Menú | Gestos | Aspecto | Ayuda |
|---|---|---|---|
| ![Menú](docs/screenshots/1-menu.png) | ![Gestos](docs/screenshots/2-gestures.png) | ![Aspecto](docs/screenshots/3-appearance.png) | ![Ayuda](docs/screenshots/4-help.png) |

## Qué hace

- **Cinco zonas:** multitarea, inicio, atrás y los dos huecos de los extremos.
- **Cinco gestos por zona:** toque, doble, triple, mantener pulsado y deslizar arriba.
- **Muchas acciones:** última app, recientes, abrir una app, acceso directo, web o contacto, linterna, captura,
  bloqueo, brillo, volumen, multimedia, No molestar, ajustes del móvil y más.
- **A tu gusto:** color, forma, tamaño, opacidad y posición, para todos los botones o cada uno.
- **Botones de ajustes rápidos:** pausar NavTap, depuración WiFi y opciones de desarrollador.
- Español e inglés. Temas claro, oscuro y OLED.
- Se oculta en horizontal, a pantalla completa, en la pantalla de bloqueo y con una app fijada.

## Instalación

1. Descarga la APK y ábrela.
2. Abre la app y entra en **Permisos**. Empieza por **Ajustes restringidos** (Android bloquea las apps instaladas
   fuera de la tienda hasta que lo permitas en la información de la app).
3. Activa accesibilidad, acceso a datos de uso y batería sin restricciones.
4. Entra en **Posición general** y pulsa **Detectar automáticamente**.

## Privacidad

- Sin permiso de Internet: nada puede salir de tu móvil.
- El único contenido de pantalla que lee es el de recientes, para saltarse las apps cerradas.
- Solo hace una captura cuando pulsas **Detectar automáticamente**, para encontrar los botones, y la descarta.

## Limitaciones conocidas

- Pensada para la navegación clásica de tres botones.
- Probada en un solo móvil: Xiaomi con HyperOS 4 (Android 17) y Nova Launcher.
- Saltarse las apps cerradas depende de la pantalla de recientes de HyperOS. Si cierras una app y haces doble
  toque al instante, puede que la vuelva a abrir.
- HyperOS puede parar el servicio. Apágalo y enciéndelo en Accesibilidad.

## Compilar

Hace falta JDK 17 y el SDK de Android.

```bash
./gradlew assembleRelease
```

Sin `keystore.properties` (o las variables `KEYSTORE_*`) se firma con la clave de depuración. Las releases las
compila el action **Build release APK**.

## Licencia

[Apache 2.0](LICENSE). Ver [NOTICE](NOTICE).

<div align="center">

Made with ❤️ by <a href="https://www.dskmusic.com/dsk_dev_redirect.php" target="_blank" rel="noopener noreferrer">DSK</a>

</div>
