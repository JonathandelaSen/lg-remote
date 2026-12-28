# Normas del proyecto

- Siempre en `main`, sin ramas.
- Todo cambio de código lleva sus tests en el mismo commit (`./gradlew testDebugUnitTest`).
- Documentación en español, salvo el README: `README.md` en inglés (el que ve la gente en GitHub) y
  `README.es.md` en español. Tienen el mismo contenido: todo cambio va en los dos.
- Textos de la app: inglés en `values/strings.xml` y cada idioma en `values-xx/strings.xml` (12 en total).
  `StringsTest` falla si falta una traducción, si sobra una clave o si hay un apóstrofo sin escapar.
  Los nombres de las teclas del mando (INPUT, Q.MENU, LIST…) no se traducen: son los del mando físico.
- Para añadir un idioma: crear `values-xx/strings.xml`, añadirlo a `localeFilters` en
  `app/build.gradle.kts`, a la lista de `StringsTest` y a la de idiomas de los dos README.
- El mando se dibuja siempre de izquierda a derecha, también en árabe (ver `RemoteScreen`).
- Antes de dar algo por bueno: compilar el release y revisarlo con capturas a 360 dp de ancho
  (`adb shell wm size 1080x2400 && adb shell wm density 480`, y luego `wm size reset` / `wm density reset`).
- Un código IR nuevo se añade a `LgKey`, a la tabla de botones de los dos README y, si hay valor publicado,
  a la tabla de `LgKeyTest`.

## Widget

- `RemoteWidget` lo pinta y emite; `WidgetButtons` son sus 8 botones y cómo se guardan (por nombre de `LgKey`: no
  renombrar teclas, o los widgets ya colocados perderían ese botón); `KeyFace` dice cómo se ve cada tecla.
- En un móvil sin infrarrojos sus botones abren la app, salvo en debug, para poder probarlos en el emulador:
  `adb shell dumpsys activity broadcasts | grep lgkey` enseña qué tecla ha mandado cada toque.
- Para probarlo con la app cerrada, `adb shell am kill`; con `force-stop` Android desactiva el widget.
- `drawable-nodpi/widget_preview.png` (selector de widgets y README) es una captura del widget de fábrica. Si
  cambia su aspecto, se vuelve a sacar.

## Firma

`release.jks` y `keystore.properties` están en la raíz y **fuera de git**. Sin ellos no se pueden
publicar actualizaciones que se instalen encima de las anteriores: no borrarlos ni moverlos.

Por lo mismo, el `applicationId` es `com.jonathandelasen.lgremote` desde la 2.0 y no se vuelve a cambiar:
Android trataría la versión nueva como otra app y no se instalaría encima. Lo comprueba `AppIdTest`.

## Capturas del README (`docs/`)

Con el emulador arrancado, instalar el APK de **debug** y abrirlo con
`adb shell am start -n com.jonathandelasen.lgremote/.MainActivity --ez screenshot true`
(oculta el aviso de «sin infrarrojos», que en el emulador siempre sale). El idioma se cambia con
`adb shell cmd locale set-app-locales com.jonathandelasen.lgremote --locales es-ES`.
Hay dos por idioma (`screenshot-en.png` / `screenshot-en-more.png` para `README.md`, y las `-es` para
`README.es.md`); la segunda se saca tras `adb shell input swipe 640 2400 640 500 400`. Todas se reducen
a 720 px de ancho con `sips --resampleWidth 720`.

## Google Play

La ficha está en `fastlane/metadata/android/<idioma>/`: título, descripción corta, descripción larga,
novedades de cada versión (`changelogs/<versionCode>.txt`) e imágenes. Hay una carpeta por idioma de la app
(con los códigos de Play: `es-ES`, `pt-BR`, `id`…). `PlayListingTest` comprueba que estén los 12 idiomas, que
los textos quepan (título 30, corta 80, larga 4000, novedades 500), las novedades de la versión actual, las
imágenes y el aviso de que la app no es de LG.

- En Play el título es «Remote for LG TV · Infrared» (traducido en cada idioma), no «LG Remote» a secas:
  Google rechaza títulos que parezcan la app oficial de otra marca. «Infrared» va escrito entero, sin «IR».
- Las imágenes se generan con `python3 fastlane/make_images.py`, con el emulador arrancado y el APK de debug
  instalado: captura la app en los 12 idiomas y Chrome las dibuja (4 capturas 1080×1920 con marco y texto,
  imagen destacada 1024×500 e icono 512×512). Los textos de las imágenes están en el script. Si cambia la
  interfaz, se vuelven a generar y se revisan.
- Firma: Play App Signing con nuestra propia clave (se subió `release.jks` con PEPK). Lo que instala Play va
  firmado igual que los APK de GitHub, así que unos se instalan encima de otros. `release.jks` es también la
  clave de subida: si se pierde, se pide otra en la Play Console y, para GitHub, se puede descargar de allí un
  APK firmado.
- fastlane (`brew install fastlane`) usa una cuenta de servicio con permiso sobre la app. Su clave es
  `play-api.json`, en la raíz y **fuera de git**, como `release.jks`.

## Publicar una versión

1. Subir `versionCode` y `versionName` en `app/build.gradle.kts`.
2. Escribir las novedades en `fastlane/metadata/android/<idioma>/changelogs/<versionCode>.txt`, en los 12 idiomas.
3. `./gradlew testDebugUnitTest assembleRelease bundleRelease`
4. Copiar `app/build/outputs/apk/release/app-release.apk` como `LG-Remote.apk` (el README enlaza a
   `releases/latest/download/LG-Remote.apk`, así que el nombre no puede cambiar).
5. Probarla antes desde Play, en pruebas internas (solo la ven los testers de la lista de la Play Console):
   `fastlane supply --track internal --aab app/build/outputs/bundle/release/app-release.aab --skip_upload_metadata true --skip_upload_images true --skip_upload_screenshots true`.
   Sin la ficha ni las imágenes: son las mismas para todos los canales y anunciarían algo que aún no está en producción.
6. Cuando esté probada, `fastlane supply --track internal --track_promote_to production --version_code N`: pasa
   esa versión a producción y sube la ficha y las imágenes.
7. `gh release create vX.Y LG-Remote.apk --title "LG Remote X.Y" --notes "…"`
