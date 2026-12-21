# Guía para publicar Pasitos en Google Play (v6.9: con anuncios y Premium)

Marca cada casilla al terminar. **Importante:** esta versión no pude compilarla aquí. Sube el proyecto a GitHub, deja que corra `Compilar APK` y, si falla algo, pásame el error.

## 0. Edita tus datos (5 min)
- [x] `app/src/main/java/com/pasitos/app/Policy.kt`: `DEVELOPER` (Studio ZA) y `CONTACT_EMAIL` ya están puestos.
- [x] `docs/privacy-policy.html`: ya tiene Studio ZA y tu correo, más los términos de uso (español e inglés).
- [ ] El nombre de paquete `com.pasitos.app` es **permanente** una vez publicada la app.

## 1. Clave de subida (una sola vez)
```
keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```
Guarda `upload.jks` y las contraseñas en un lugar seguro. **No la subas a GitHub** (ya está en `.gitignore`). Activa **Play App Signing** al crear la app.

## 2. AdMob (anuncios)
1. Crea una cuenta en https://admob.google.com y registra la app Android "Pasitos" (puedes hacerlo antes de publicarla).
2. Crea **dos** unidades de anuncio: un **Banner** y un **Intersticial** (pantalla completa). Obtendrás 3 IDs:
   - ID de la app: `ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY`
   - ID del banner: `ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ`
   - ID del intersticial: `ca-app-pub-XXXXXXXXXXXXXXXX/WWWWWWWWWW`
   Al registrar la app, responde **"No"** a "¿está publicada en una tienda?": la vinculas con Play cuando la publiques.
3. Configura el **formulario de consentimiento** en AdMob: *Privacidad y mensajes*, crea un mensaje para el **EEE y Reino Unido** (obligatorio para mostrar anuncios allí). Sin esto, esos usuarios no verán anuncios.
4. Pon tus IDs reales (sin ellos, el build usa los IDs de **prueba** de Google y verás "Test Ad"):
   - GitHub: secretos `ADMOB_APP_ID`, `ADMOB_BANNER_ID` y `ADMOB_INTERSTITIAL_ID`.
   - Local: líneas `admobAppId=`, `admobBannerId=` y `admobInterstitialId=` en `keystore.properties`.
5. **Nunca publiques con IDs de prueba** (no generan ingresos). Y **nunca hagas clic en tus propios anuncios reales** (AdMob puede suspender la cuenta); para probar usa los IDs de prueba.
6. Opcional pero recomendado: publica un `app-ads.txt` en tu sitio web (AdMob te explica cómo) y pon esa web en tu ficha de Play.

## 3. Premium: suscripción mensual (Google Play Billing)
Premium es una **suscripción mensual con renovación automática**. El precio lo pones tú; la app lo lee de Google Play.
1. Play Console: *Monetizar con Play, Productos, Suscripciones, Crear suscripción*.
2. **ID del producto: `pasitos_premium_monthly`** (exactamente así). Nombre: "Pasitos Premium". Descripción: "Quita los anuncios y desbloquea meta propia, plan a tu medida, estadísticas, menú interactivo, lista de compras, reto de 4 semanas y colores."
3. Dentro de la suscripción, **agrega un plan base**: ID `mensual`, tipo *renovación automática*, período de facturación **1 mes**. Fija el **precio** (Play te deja ajustarlo por país) y **activa** el plan base y la suscripción.
4. Necesitas un **perfil de pagos / comerciante** de Google y completar los datos fiscales.
5. Para probar: añade tu correo como **tester de licencia** (*Configuración, Pruebas de licencia*) y prueba desde un track de pruebas, no desde un APK suelto. Las suscripciones de prueba se renuevan cada pocos minutos.
6. El usuario cancela desde Google Play (*Pagos y suscripciones*). La app tiene un botón "Administrar suscripción". Los reembolsos los gestiona Google Play.

> Nota: la app comprueba Premium en el teléfono con Google Play. Es suficiente para empezar; si más adelante ves piratería, se puede añadir verificación en un servidor.

## 4. Compila el AAB firmado
**Opción A: GitHub Actions**
1. `base64 -w0 upload.jks` (Mac: `base64 -i upload.jks`).
2. *Settings, Secrets and variables, Actions*: crea `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` (`upload`), `KEY_PASSWORD`, `ADMOB_APP_ID`, `ADMOB_BANNER_ID`, `ADMOB_INTERSTITIAL_ID`.
3. *Actions*, **Compilar AAB firmado (Google Play)**, *Run workflow*. Descarga **pasitos-aab** y guarda **pasitos-mapping**.

**Opción B: local** (`keystore.properties` junto a `settings.gradle.kts`):
```
storeFile=upload.jks
storePassword=TU_CONTRASEÑA
keyAlias=upload
keyPassword=TU_CONTRASEÑA
admobAppId=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
admobBannerId=ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ
admobInterstitialId=ca-app-pub-XXXXXXXXXXXXXXXX/WWWWWWWWWW
```
y `gradle bundleRelease`. Cada versión nueva: sube `versionCode` (ahora 11).

## 5. Política de privacidad (URL pública)
GitHub Pages: *Settings, Pages, Deploy from a branch, main, carpeta /docs*. URL: `https://TU-USUARIO.github.io/TU-REPO/privacy-policy.html`. Ponla en *Contenido de la app, Política de privacidad* y comprueba que abre.

## 6. Cuenta de desarrollador
- [ ] Cuenta en https://play.google.com/console (25 USD, pago único) + verificación de identidad.
- [ ] Cuenta **personal nueva**: prueba cerrada con **12 testers durante 14 días seguidos** antes de producción. Verifica el requisito vigente en Play Console.

## 7. Contenido de la app (Play Console)
| Formulario | Qué responder |
|---|---|
| Política de privacidad | URL del paso 5 |
| **Anuncios** | **Sí**, contiene anuncios |
| Compras integradas | Se muestra automáticamente al subir un AAB con Billing |
| **ID de publicidad** | **Sí**, la app lo usa. Finalidad: **Publicidad o marketing** (y análisis/prevención de fraude) |
| Acceso a la app | Todo accesible, sin inicio de sesión |
| Público objetivo | **18 años o más** |
| Clasificación de contenido | IARC: **No** a violencia, sexo, drogas, apuestas, chat entre usuarios, ubicación. Sí a "compras de bienes digitales". Resultado esperado: apto para todos |
| App de noticias / COVID-19 / gobierno / finanzas | **No** a todo |
| Apps de salud | Función: **Actividad y estado físico** y **Nutrición y control de peso**: marca solo "nutrición/alimentación" si el formulario lo ofrece como información general. **No** es app médica, no usa Health Connect, no ofrece diagnósticos |

### Seguridad de los datos (exacto para Pasitos v6.0)
*¿Recopilas o compartes datos?* → **Sí**. Según la guía de Google para su SDK de anuncios (revísala: https://developers.google.com/admob/android/privacy/play-data-disclosure), el SDK recopila y comparte automáticamente:

| Tipo de dato en Play | Recopilado | Compartido | Finalidad | Opcional |
|---|---|---|---|---|
| Ubicación aproximada (viene de la dirección IP) | Sí | Sí | Publicidad o marketing; Análisis; Prevención de fraude y seguridad | Sí |
| Actividad en la app: interacciones con la app | Sí | Sí | Publicidad o marketing; Análisis; Prevención de fraude | Sí |
| Información y rendimiento de la app: registros de fallos y diagnósticos | Sí | Sí | Análisis; Prevención de fraude | Sí |
| Dispositivo u otros ID (ID de publicidad, ID del conjunto de apps) | Sí | Sí | Publicidad o marketing; Análisis; Prevención de fraude | Sí |

- *¿Cifrado en tránsito?* **Sí** (TLS).
- *¿Pueden pedir borrar sus datos?* Responde según tu caso; los datos de la app están en el teléfono (botón "Borrar mis datos") y los de anuncios los controla Google (ID de publicidad en Ajustes de Android).
- **Pasos, plan y datos de salud: NO se recopilan ni comparten** (nunca salen del teléfono). No declares "Salud y estado físico".
- Si Google actualiza su guía, actualiza tu formulario.

### Declaración de servicio en primer plano (tipo "Salud")
Marca **Salud** y pega:

> Pasitos cuenta los pasos del usuario con el sensor del teléfono. El conteo empieza al abrir la app (el usuario puede detenerlo con el botón "Detener conteo") y el servicio en primer plano permite seguir contando con la app cerrada o la pantalla apagada; de lo contrario Android detendría el conteo y se perderían pasos. Mientras está activo se muestra una notificación persistente con los pasos de hoy. El servicio usa el permiso de reconocimiento de actividad (ACTIVITY_RECOGNITION).

Video corto (30-60 s, enlace de YouTube "no listado"): abrir la app, conceder el permiso, ver la notificación con los pasos, pulsar "Detener conteo".

## 8. Ficha
- [ ] Textos: `ficha-es.txt` y `ficha-en.txt` (ya incluyen aviso de anuncios, compra integrada y aviso de salud).
- [ ] Ícono 512 px y gráfico 1024x500 en `graphics/`.
- [ ] **Capturas de pantalla** (mínimo 2): Hoy, Plan (Súper Free), Premium, Perfil. Las tomas tú en tu teléfono. Si muestras el Premium en capturas, hazlo con la compra de prueba.

## 9. Contenido de nutrición: reglas de Play y buenas prácticas
- Mantén el contenido como **información general y educativa** (ya lo está). No prometas bajar de peso ni curar ni prevenir enfermedades, ni en la ficha ni en las capturas.
- Si algún día añades **planes de adelgazamiento o dietas con calorías objetivo**, la política de salud de Play es más estricta; consúltala antes.
- El descargo de responsabilidad está en la app (Perfil, Declaraciones de políticas) y en la política web. **Aun así, un descargo no te protege de todo**: no incluyas consejos personalizados ni cifras de dieta; para eso hace falta un profesional.
- Considera que un abogado o un dietista-nutricionista revise los textos de nutrición antes de publicar.

## 10. Subir y probar
- [ ] *Pruebas, Prueba cerrada*: sube `app-release.aab`, añade testers, envía a revisión. 14 días seguidos con 12 testers.
- [ ] Prueba en teléfono real: conteo automático al abrir, reinicio del teléfono, anuncios (de prueba), compra con tester de licencia, restaurar compra, "Borrar mis datos".
- [ ] Solicita producción cuando se cumpla.

## Qué cambió en la versión 6.0
- **Conteo automático:** al abrir la app (con permiso), empieza a contar en segundo plano solo. Si pulsas "Detener conteo", no se reinicia hasta que pulses "Iniciar".
- **Internet y anuncios** (Google AdMob) con formulario de consentimiento (UMP). Premium los quita.
- **Plan** tiene 3 pestañas: **Pasos** (con deslizadores), **Comida** (calculadora de calorías) y **Tips** (consejos que se abren al tocar). **Premium** tiene su propia pestaña en la barra de abajo.
- **Premium** (suscripción mensual con Google Play Billing): presentación animada si no lo tienes; con Premium: sin anuncios, meta propia, plan a tu medida, estadísticas, 4 días de descanso, color de la app, menú interactivo (clásico, veggie, proteína), lista de compras con casillas, reto de 4 semanas y guía de caminatas largas.
- **Políticas actualizadas** (en la app y en `docs/`): anuncios, datos de AdMob, compra Premium, permisos nuevos y descargo de responsabilidad educativo.
- AdMob usa el SDK "Legacy" (25.6.0), que Google ya marcó como modo mantenimiento; funciona, pero conviene migrar al "GMA Next-Gen SDK" más adelante.


## Cambios de la 6.9 revisada
- Los anuncios a pantalla completa ya **no** salen al pulsar Iniciar/Detener conteo ni al agregar un alimento: solo al vaciar una comida de 3 o más alimentos (30 %), con los límites de siempre (24 h de gracia, 5 min, 3 al día).
- Nueva **Copia de seguridad** en Perfil: exportar e importar el historial como texto.
- Enlace a **Términos y política** junto al botón de suscripción.
- Aviso para personas con trastornos alimentarios en la calculadora de comida.
- AdMob SDK 25.6.0; versionCode 10 / versionName 6.9; el aviso de release revisa también el intersticial.

## Cambios de la 6.9.1
- **Arranque del conteo más rápido:** el botón responde al instante. El SDK de anuncios se inicia en otro hilo y después de pintar la pantalla, y el trabajo pesado (guardar, leer el sensor) ya no corre en el hilo principal. El servicio de conteo arranca lo primero.
- **Copia de seguridad** con explicación en pantalla: cómo guardarla, cómo recuperarla y qué incluye.

## Cambios de la 6.9.2: IDs reales de AdMob
- Los IDs reales de AdMob de Pasitos ya están dentro del proyecto (`app/build.gradle.kts`). **No necesitas secretos de GitHub para AdMob.**
- **Debug (APK de pruebas):** siempre usa los IDs de PRUEBA de Google ("Test Ad"). Así nunca haces clic en anuncios reales por accidente.
- **Release (AAB de Play):** usa tus IDs reales. Los secretos `ADMOB_*` siguen funcionando, pero son opcionales y tienen prioridad.
- Pendiente en AdMob: pagos, mensaje de consentimiento (UMP) y **Agregar tienda** cuando la app esté publicada.
