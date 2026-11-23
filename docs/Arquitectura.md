# Arquitectura móvil e integración con la web

## Modo demo local

AppContainer selecciona DemoMarketRepository por defecto, sin invocar REST. El catálogo y sus 24 imágenes se distribuyen en app/src/main/assets. RoomDemoStore guarda un snapshot atómico de cuentas con hashes PBKDF2, productos, carritos, pedidos y sesión en la base local. El repositorio serializa operaciones con Mutex y publica el nuevo estado solo después de persistirlo. Comprueba sesión, rol, stock y saldo antes de confirmar compras o CRUD.

El cliente no recibe el listado de usuarios ni pedidos ajenos. El administrador puede gestionar el catálogo y las cuentas, pero no quitarse su propio rol, bloquearse ni eliminarse. El historial conserva las skins retiradas. Un fallo de almacenamiento no confirma una operación en pantalla. Esta es una simulación local para la evaluación; no proporciona autorización de servidor.

Los repositorios remoto y demo implementan la misma interfaz MarketRepository. Ajustes avanzados permite alternarlos reiniciando las dependencias. Cada modo conserva sus propias cuentas y operaciones.

## Pantallas de SkinMarket

| SkinMarket web | SkinMarket Android |
| --- | --- |
| Inicio, catálogo y detalle | Mercado con búsqueda, filtros, destacadas y detalle de skin |
| Login y registro | Acceso desde Perfil |
| Carrito | Cantidades, total y confirmación de compra |
| Inventario e historial | Inventario con pestañas de adquisiciones y Compras |
| Saldo y cuenta | Perfil con saldo, recarga virtual, moneda y sesión |
| Panel administrativo | Resumen, Productos y Usuarios para el rol ADMIN |

## Flujo de una acción

El composable recibe un estado y una función. La acción pasa al ViewModel, que ejecuta una corrutina en viewModelScope. El repositorio invoca Retrofit; OkHttp añade Bearer y la cabecera de seguridad. El backend valida y modifica MySQL. El repositorio vuelve a consultar los datos y publica MarketState en StateFlow. Compose observa con collectAsStateWithLifecycle.

El repositorio serializa las mutaciones con Mutex para evitar que dos cambios del carrito se calculen sobre la misma cantidad anterior. Las compras conservan la misma requestKey ante un fallo de red incierto; el servidor impide cobrarla de nuevo. El total que muestra el teléfono es informativo: el servidor recalcula el importe con sus precios.

## Datos y almacenamiento

| Dato | Fuente principal | Persistencia móvil |
| --- | --- | --- |
| Cuenta, rol, saldo | MySQL, endpoints de usuarios | Estado de pantalla en memoria |
| JWT de acceso | Login o refresh | Solo memoria |
| Refresh | Cookie del backend | AES/GCM con clave Android Keystore |
| Catálogo | REST de productos | Caché JSON en Room, separada por servidor |
| Carrito, compra e inventario | REST de pedidos y MySQL | Estado en memoria; se recarga desde API |
| Moneda y tema | Teléfono | Room, separados por cuenta |

## Conexión

La URL base termina en /api/v1/. En el emulador, 10.0.2.2 corresponde al PC. En un dispositivo con adb reverse puede usarse 127.0.0.1. En la nube se usa HTTPS. La app solo almacena la URL pública del servidor, no credenciales de MySQL ni el secreto de firma JWT.

| Pantalla | Endpoints principales |
| --- | --- |
| Login/registro | POST auth/login, auth/register, auth/refresh, auth/logout |
| Mercado/detalle | GET products, products/{id} |
| Carrito | GET cart, PUT cart/{productId} |
| Compra/billetera | POST orders, wallet/top-up |
| Inventario/historial | GET inventory, orders |
| Productos ADMIN | POST/PUT/DELETE products |
| Usuarios ADMIN | GET/POST/PUT/DELETE admin/users |
| Resumen ADMIN | GET admin/orders, products y admin/users |

## Validaciones y permisos

Validation.kt verifica correo, contraseña con límite UTF-8 de BCrypt, nombre, precio, stock, imagen y URL de servidor. AuthViewModel y AdminViewModel publican errores de campo. El cliente HTTP traduce errores HTTP a avisos. El backend vuelve a validar todas las operaciones; ocultar un botón no constituye autorización.
