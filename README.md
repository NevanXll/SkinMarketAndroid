# SkinMarket Pro Android

<img src="docs/skinmarket-icon.svg" alt="Ícono de SkinMarket Pro" width="96">

Aplicación Android nativa para explorar un catálogo de skins de Counter-Strike 2, simular compras y administrar productos y usuarios. Está desarrollada con Kotlin, Jetpack Compose y Material 3, con arquitectura MVVM, StateFlow, Room y Retrofit.

## Descargar la aplicación

[Descargar APK firmado de SkinMarket Pro 1.0.0](https://github.com/NevanXll/SkinMarketAndroid/releases/download/v1.0.0/SkinMarket-Android-release.apk)

El APK requiere Android 8.0 o posterior. La app inicia en modo demo y funciona sin conexión. La descarga está disponible para quienes tienen acceso al repositorio.

## Demo sin servidor (modo predeterminado)

La demo funciona sin conexión. Incluye 24 skins con imágenes integradas, registro e inicio de sesión local, carrito, compras, inventario y administración. Room conserva los datos y la sesión al cerrar la app.

| Rol | Correo | Contraseña |
| --- | --- | --- |
| Cliente | cliente@skinmarket.cl | Cliente123 |
| Administrador | admin@skinmarket.cl | Admin123 |

También puedes usar los botones Cliente demo y Admin demo en Acceso. Cada cuenta empieza con 12.500 USD virtuales. El cliente solo compra y consulta sus datos; ADMIN gestiona productos y usuarios. Las validaciones y permisos se aplican en DemoMarketRepository, además de la interfaz. Las contraseñas locales se guardan como hashes PBKDF2 con sal, sin guardar el texto original. Usar únicamente datos de prueba.

Desde **Perfil → Ajustes avanzados** puedes conectar la app al backend Spring Boot y MySQL de SkinMarket. La demo conserva sus propias cuentas y compras.

## Abrir y ejecutar

1. Abrir esta carpeta en Android Studio y sincronizar Gradle. Usar JDK 21 o el JDK compatible de Android Studio; el código se compila para Java 17.
2. Tener Android SDK 36 instalado. El dispositivo o emulador debe tener Android 8.0/API 26 o superior.
3. Ejecutar la app con Run. El modo demo se abre por defecto.

En Windows:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug
.\gradlew.bat testDebugUnitTest
```

En Linux/macOS usar `./gradlew`. Android Studio crea `local.properties` con la ruta SDK de cada equipo. `local.properties.example` documenta la configuración de URL; no contiene claves ni contraseñas.

## Instalar en un teléfono

El comando `assembleDebug` genera `app/build/outputs/apk/debug/app-debug.apk`. Con depuración USB habilitada:

```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Para el modo conectado, inicia el backend de SkinMarket con `docker compose up -d`. En Perfil > Ajustes avanzados configura `http://10.0.2.2:8080/api/v1/` en un emulador, o `http://127.0.0.1:8080/api/v1/` en un teléfono después de ejecutar `adb reverse tcp:8080 tcp:8080`. La compilación release exige HTTPS. Cambiar de modo descarta la sesión.

## Firma del APK de lanzamiento

En Android Studio puedes usar **Build → Generate Signed Bundle / APK**, escoger **APK**, seleccionar el almacén de claves y su alias, y elegir **release**.

Para firmar con Gradle, configura estas variables de entorno en la sesión que ejecuta la compilación.

| Variable | Valor |
| --- | --- |
| `SKINMARKET_RELEASE_STORE_FILE` | Ruta de tu keystore |
| `SKINMARKET_RELEASE_STORE_PASSWORD` | Contraseña del keystore |
| `SKINMARKET_RELEASE_KEY_ALIAS` | Alias de la clave de lanzamiento |
| `SKINMARKET_RELEASE_KEY_PASSWORD` | Contraseña de la clave |

```powershell
.\gradlew.bat :app:assembleRelease
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

Usa el `apksigner` incluido en Android SDK Build Tools. Guarda el keystore y sus contraseñas fuera del repositorio. Android requiere la misma clave para instalar una actualización sobre un APK existente.

## Funciones

- **Mercado** con búsqueda, categorías, rareza, colección, exterior, rango de precios, orden y detalle de cada skin.
- **Acceso** con login, registro y validación por campo. En modo conectado se usa la cuenta de la web y la sesión JWT.
- **Carrito** con cantidades, total y controles de saldo y stock. Las compras se guardan en Room en la demo y en MySQL en el modo conectado.
- **Inventario y Compras** con las skins adquiridas y el historial de pedidos de la cuenta.
- **Perfil** con saldo virtual, moneda USD/CLP y ajustes.
- **Administración** con resumen de ventas, stock por categoría, skins más vendidas, pedidos recientes y CRUD de productos y usuarios.

La app muestra precios en USD y CLP con una tasa fija de 950 CLP por USD. Los importes internos se calculan en USD con `BigDecimal`.

## Estructura

```text
app/src/main/java/cl/skinmarket/app/
  data/
    auth/          Repositorio de acceso e interfaz de sesión
    local/         Room y sesión cifrada del modo conectado
    model/         Productos, usuario, carrito, pedidos y estados
    remote/        Retrofit, DTO HTTP, cookies y renovación JWT
    repository/    Repositorios de mercado y datos locales
  di/              AppContainer e inyección manual
  ui/
    auth/          Login y AuthViewModel
    registro/      Registro de cliente
    home/          Mercado, filtros y HomeViewModel
    detalle/       Detalle de skin y DetailViewModel
    carrito/       Carrito y confirmación
    inventario/    Inventario e historial de compras
    perfil/        Saldo, ajustes de cuenta y conexión
    admin/         Panel administrativo y AdminViewModel
    navigation/    NavHost y barra inferior
    components/    Componentes reutilizables
    theme/         Material 3 y colores SkinMarket
  util/            Validaciones, filtros, moneda y totales
```

`MarketViewModel` comparte el estado del mercado y las preferencias con las pantallas. Los ViewModel de formularios y detalle gestionan su estado específico. La UI envía acciones; los repositorios realizan las operaciones y el servidor decide permisos, saldo y stock.

## Seguridad y datos

En modo conectado, el JWT de acceso vive en memoria. La cookie de renovación se cifra con AES/GCM y una clave de Android Keystore. Spring Security comprueba la autorización y MySQL conserva el saldo y las compras.

## Pruebas

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
.\gradlew.bat lintDebug
```

Las pruebas unitarias verifican validaciones, filtros, dinero, roles, renovación, repositorios y ViewModel. Las pruebas instrumentadas comprueban Room, cifrado y componentes Compose. `DemoJourneyTest` comprueba los roles y el flujo de compra sin conexión. `BackendJourneyTest` requiere el backend activo. Los resultados están en `docs/Pruebas.md`.

## Referencia y alcance

Las pantallas corresponden a los flujos de SkinMarket web adaptados a la navegación móvil. El mapa de pantallas y datos está en `docs/Arquitectura.md`.

SkinMarket es un proyecto independiente de Valve. Las compras usan saldo virtual. Los datos del catálogo provienen de [ByMykel/CSGO-API](https://github.com/ByMykel/CSGO-API).
