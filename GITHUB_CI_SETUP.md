# Configuración Única de GitHub CI para VYB (Cero cambios de JSON o SHA-1)

Con el flujo automatizado de `.github/workflows/android.yml`, **ya no necesitas subir `app/google-services.json` ni registrar un nuevo SHA-1 en cada compilación**.

## Opción rápida (Funciona directo con `app-debug`)
El repositorio ya incluye el `debug.keystore.base64` fijo y el `app/google-services.json` alineado con el SHA-1 `7F:B0:D9:83:7B:9B:23:1B:EF:DA:31:F0:59:7B:0F:13:99:24:49:A6`. Si no configuras secretos adicionales, GitHub Actions usa exactamente esa misma firma fija en cada build y el SHA-1 nunca cambia.

## Configuración permanente recomendada (una sola vez en GitHub Secrets)
Ve a **GitHub → Tu repositorio → Settings → Secrets and variables → Actions → New repository secret** y agrega estos secretos una sola vez:

1. **`GOOGLE_SERVICES_JSON_BASE64`** (recomendado)
   - Codifica tu `app/google-services.json` actualizado en Base64:
     - macOS / Linux: `base64 -w 0 app/google-services.json` (en macOS: `base64 -i app/google-services.json | tr -d '\n'`)
     - Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("app\google-services.json"))`
   - Pega el resultado en el secreto `GOOGLE_SERVICES_JSON_BASE64`. En cada push, CI lo inyectará automáticamente.

2. **Firma fija permanente (elige Debug o Release):**
   - **Para builds `app-debug` con firma fija en Secrets:** agrega `DEBUG_KEYSTORE_BASE64` con el contenido Base64 de tu `debug.keystore`.
   - **Para builds `vyb-release` firmadas para producción:** agrega estos secretos:
     - `KEYSTORE_BASE64`: tu archivo `.jks` codificado en Base64.
     - `STORE_PASSWORD`: contraseña del keystore.
     - `KEY_PASSWORD`: contraseña del alias `upload`.
     - `EXPECTED_SHA1` (opcional para Release): huella SHA-1 esperada con dos puntos (`AA:BB:...`) para bloquear también tu firma de producción.
   - Registra el SHA-1 de ese keystore **una sola vez** en Firebase Console (`Configuración del proyecto → Tus apps → com.aistudio.vyb.krxmvp → Agregar huella digital`), descarga el `google-services.json` actualizado y guárdalo en `GOOGLE_SERVICES_JSON_BASE64`.

3. **App Check para Gemini IA (Debug y Release):**
   - **En APK Debug (GitHub Actions):** abre Firebase Console → **App Check → Apps → com.aistudio.vyb.krxmvp → Administrar tokens de depuración**, crea o pega un token UUID y guárdalo en GitHub Secrets como `FIREBASE_APPCHECK_DEBUG_TOKEN`. También puedes copiar el token local del teléfono con 1 toque desde el aviso de error de IA si aún no lo agregaste a GitHub Secrets.
   - **En APK Release:** la app activa automáticamente **Play Integrity** (solo registra el SHA-256 de tu keystore en Firebase Console → App Check → Play Integrity) o **reCAPTCHA Enterprise** si agregas el secreto `RECAPTCHA_SITE_KEY`.
   - `MAPS_API_KEY`: clave de Google Maps para mapas en vivo.

4. **Notificaciones Push FCM en tiempo real (app cerrada / segundo plano):**
   - Las Cloud Functions de FCM viven en `functions/index.js` y envían payloads `high` priority con el contador exacto `unreadCount` para el badge del ícono.
   - **Despliegue rápido por terminal (una sola vez):**
     ```bash
     cd functions && npm install && cd ..
     firebase login
     firebase deploy --only functions
     ```
   - **O desde GitHub Actions:** agrega el secreto `FIREBASE_TOKEN` (obtenido con `firebase login:ci`) y ejecuta manualmente el workflow **Deploy VYB FCM Cloud Functions** (`.github/workflows/deploy-functions.yml`).

## Bloqueo estricto y verificación automática en cada compilación
- El workflow **nunca genera keystores aleatorios** y **detiene la compilación automáticamente (`exit 1`)** si el keystore activo, `app/google-services.json` o el certificado embebido en la APK final difieren del SHA-1 fijado (`7F:B0:D9:83:7B:9B:23:1B:EF:DA:31:F0:59:7B:0F:13:99:24:49:A6` en debug o `EXPECTED_SHA1` en release).
- Al finalizar cada workflow en GitHub Actions, revisa la pestaña **Summary** del build: muestra el `SHA-1 Keystore`, el `SHA-1 Verificado en APK`, `SHA-256`, estado de **App Check IA** y el origen del `google-services.json`.
- Dentro de la app instalada en tu teléfono, también puedes ir a **Perfil → Configuración → Estado técnico y firma (CI)** para ver y copiar con un toque el SHA-1 exacto de la APK instalada.
