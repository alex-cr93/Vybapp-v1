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
   - **Para builds `vyb-release` firmadas para producción:** agrega estos 3 secretos:
     - `KEYSTORE_BASE64`: tu archivo `.jks` codificado en Base64.
     - `STORE_PASSWORD`: contraseña del keystore.
     - `KEY_PASSWORD`: contraseña del alias `vyb-release-key`.
   - Registra el SHA-1 de ese keystore **una sola vez** en Firebase Console (`Configuración del proyecto → Tus apps → com.aistudio.vyb.krxmvp → Agregar huella digital`), descarga el `google-services.json` actualizado y guárdalo en `GOOGLE_SERVICES_JSON_BASE64`.

3. **Servicios opcionales (una sola vez):**
   - `MAPS_API_KEY`: clave de Google Maps para mapas en vivo.
   - `FIREBASE_APPCHECK_DEBUG_TOKEN`: token de depuración de App Check para pruebas en modo debug.

## Verificación automática en cada compilación
- Al finalizar cada workflow en GitHub Actions, revisa la pestaña **Summary** del build: muestra el `SHA-1`, `SHA-256`, origen del `google-services.json` y confirma si el SHA-1 coincide con Firebase.
- Dentro de la app instalada en tu teléfono, también puedes ir a **Perfil → Configuración → Estado técnico y firma (CI)** para ver y copiar con un toque el SHA-1 exacto de la APK instalada.
