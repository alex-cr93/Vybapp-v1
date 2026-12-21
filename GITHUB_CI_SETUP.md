# Configuración Única de Firma Release Permanente para VYB (GitHub Actions)

Con esta configuración, **todas las APKs de VYB compiladas en GitHub Actions comparten exactamente el mismo certificado Release y un `versionCode` siempre creciente**, por lo que podrás actualizar la app directamente encima en tu teléfono **sin desinstalarla nunca más** ni volver a cambiar el SHA-1.

---

## Paso 1 — Obtener tu Keystore Permanente de Release (UNA SOLA VEZ)

- **Si ya tienes tu propio `.jks` con alias `upload`:** úsalo directamente y salta al Paso 2.
- **Si aún no tienes un keystore Release permanente:**
  1. En GitHub, ve a **Actions → Generate Permanent VYB Release Keystore (One-Time Setup) → Run workflow**.
  2. Escribe `SI` en la confirmación y ejecútalo **una sola vez**.
  3. Descarga el artefacto privado `vyb-one-time-release-bundle` (se borra automáticamente en 1 día) y guarda el archivo `vyb-release-upload.jks` en un respaldo seguro (Google Drive / gestor de contraseñas).
  4. Abre `GITHUB_SECRETS_SETUP.txt` dentro del paquete descargado: ahí vienen listos los valores exactos para copiar y pegar.

---

## Paso 2 — Guardar los 5 Secretos Permanentes en GitHub (UNA SOLA VEZ)

Ve a **GitHub → Tu repositorio → Settings → Secrets and variables → Actions → New repository secret**:

1. **`KEYSTORE_BASE64`**: tu `.jks` codificado en Base64 en una sola línea.
2. **`STORE_PASSWORD`**: contraseña del keystore.
3. **`KEY_PASSWORD`**: contraseña del alias `upload`.
4. **`EXPECTED_SHA1`**: huella SHA-1 exacta con dos puntos (`AA:BB:...`) de tu keystore Release. **Obligatorio** para impedir que una clave distinta pase por error.
5. **`GOOGLE_SERVICES_JSON_BASE64`**:
   - Abre **Firebase Console → Configuración del proyecto → Tus apps → `com.aistudio.vyb.krxmvp` → Agregar huella digital**.
   - Registra **ambas huellas** de tu keystore Release: el **SHA-1** y el **SHA-256**.
   - Descarga el `google-services.json` actualizado, codifícalo en Base64 y pégalo en `GOOGLE_SERVICES_JSON_BASE64`:
     - macOS / Linux: `base64 -w 0 app/google-services.json` (en macOS: `base64 -i app/google-services.json | tr -d '\n'`)
     - Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("app\google-services.json"))`

### Secretos opcionales recomendados
- **`MAPS_API_KEY`**: clave de Google Maps para mapas en vivo.
- **`TURN_CREDENTIALS_URL`** *(recomendado para llamadas 4G/5G con Metered.ca)*: pega directamente tu URL de credenciales de **Metered.ca** (`https://<tu-app>.metered.live/api/v1/turn/credentials?apiKey=...`). También puedes usar las 3 variables estáticas **`TURN_SERVER_URLS`**, **`TURN_USERNAME`** y **`TURN_CREDENTIAL`** de Metered.ca (o como alternativa opcional, `CLOUDFLARE_TURN_KEY_ID` + `CLOUDFLARE_TURN_API_TOKEN`).
- **`RECAPTCHA_SITE_KEY`**: opcional si usas reCAPTCHA Enterprise en Release (si no está definido, Release usa **Play Integrity** automáticamente al registrar el SHA-256 en Firebase App Check).
- **`FIREBASE_APPCHECK_DEBUG_TOKEN`**: solo necesario si ejecutas manualmente una compilación `debug` puntual desde `workflow_dispatch`.
- **`FIREBASE_SERVICE_ACCOUNT`** *(recomendado, sin necesidad de computadora)*: para desplegar automáticamente las Cloud Functions de notificaciones push instantáneas (`.github/workflows/deploy-functions.yml`). Desde el navegador del teléfono abre **Firebase Console → Configuración del proyecto → Cuentas de servicio → Generar nueva clave privada**, abre el archivo `.json` descargado, copia todo su contenido y pégalo en GitHub Secrets como `FIREBASE_SERVICE_ACCOUNT`.
- **`FIREBASE_TOKEN`** *(respaldo opcional)*: alternativa clásica si prefieres desplegar Cloud Functions con token de Firebase CLI en lugar de `FIREBASE_SERVICE_ACCOUNT`.

---

## Cómo funcionan las garantías automáticas en cada compilación

1. **Cero caídas silenciosas a Debug:** En cada `push`, el workflow exige modo **Release** con tus secretos permanentes. Si falta alguno, la compilación se detiene (`exit 1`) con el motivo exacto en vez de firmar en silencio con otro certificado.
2. **Bloqueo estricto de SHA-1 antes y después de compilar:**
   - Pre-build: valida alias `upload`, compara SHA-1 contra `EXPECTED_SHA1` y verifica paridad con `app/google-services.json`.
   - Post-build: verifica la APK final con **`apksigner verify --print-certs`** (esquemas v1, v2 y v3) y `keytool` antes de subir el artefacto.
3. **`versionCode` siempre creciente:** Cada ejecución de GitHub Actions asigna automáticamente `versionCode = 100 + github.run_number` y `versionName = 1.3.<n>` (empezando en `1.3.1` y subiendo a `1.3.2`, `1.3.3`...), permitiendo actualizaciones directas (*in-place*) sin desinstalar.
4. **Verificación en el teléfono:**
   - En **Perfil → Configuración → Firma y compilación**, puedes ver y copiar el **SHA-1**, **SHA-256**, **variante (`Release` / `Debug`)** y **`versionCode`** de la APK instalada.
   - Si alguna vez la app instalada tiene una firma distinta (por ejemplo, al migrar por primera y única vez desde una APK `Debug` vieja a tu nueva APK `Release`), desinstala esa única versión vieja e instala la nueva `vyb-release`. De ahí en adelante **todas las actualizaciones se instalarán directamente encima**.
