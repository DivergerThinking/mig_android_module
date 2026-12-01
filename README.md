# 📌 Madrid In Game Android SDK

## 🚀 Instalación

Para agregar la librería a tu proyecto, usa **JitPack** en tu archivo `build.gradle`:

```gradle
repositories {
    maven { url 'https://jitpack.io' }
}

dependencies {
    implementation("com.github.DivergerThinking:mig_android_module:3.0.1")
}
```

---

## 📌 Uso del Módulo

Desde la versión **3.0.0** el módulo se autentica con el **`id_token` de Azure AD B2C** de la sesión que ya tiene la app (MSAL). El módulo abre con él su propia sesión segura en el servidor de Madrid in Game y, cuando caduca (1 h), pide un token nuevo a la app mediante `idTokenProvider`. La app **no** pasa email, DNI ni nombre: la identidad sale del token validado en el servidor.

### **📌 Punto de entrada**

```kotlin
import com.diverger.mig_android_sdk.MadridInGameAndroidModuleEntryPoint
import com.diverger.mig_android_sdk.auth.MIGIdTokenProvider

fun abrirEsports(context: Context, idToken: String, auth: AuthService) {
    MadridInGameAndroidModuleEntryPoint.launch(
        context = context,
        idToken = idToken, // IAuthenticationResult.account.idToken de la sesión actual
        idTokenProvider = MIGIdTokenProvider { forceRefresh ->
            // acquireTokenSilent con forceRefresh y devolver account.idToken.
            // Lanzad una excepción si el usuario tiene que volver a iniciar sesión.
            auth.silentIdToken(forceRefresh)
        },
        logoMIG = R.drawable.logo_mig,
        qrMiddleLogo = R.drawable.qr_middle_logo,
    )
}
```

También se puede embeber en Compose con `MadridInGameAndroidModule(idToken, idTokenProvider, logoMIG, qrMiddleLogo)`.

### Parámetros

- **idToken** — `id_token` de B2C de la sesión actual, sin modificar.
- **idTokenProvider** — `suspend (forceRefresh: Boolean) -> String`. El módulo lo llama cuando necesita un token nuevo. Con `forceRefresh = true` el anterior fue rechazado: pedid uno nuevo a MSAL. Si MSAL requiere interacción, lanzad una excepción y el módulo mostrará «sesión caducada» (sin bucles).
- **logoMIG / qrMiddleLogo** — recursos drawable opcionales.
- **isPreRelease** — `true` para el entorno PRE (por defecto `false`, PRO).

El token y la sesión solo viven en memoria del proceso: nunca se guardan en disco ni viajan en el `Intent`.

### Migración desde 2.x

Las firmas `launch(context, email, accessToken, …)`, `launch(context, madridInGameUserData, accessToken)` y la clase `MadridInGameUserData` se han eliminado: el token estático de Directus ya no es válido. Sustituid la llamada por la anterior.

---
