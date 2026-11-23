# Verificación de SkinMarket Android

## Firma de lanzamiento

`assembleRelease` generó el APK con la clave de lanzamiento de SkinMarket Pro. `apksigner verify --verbose --print-certs` confirmó la firma v2 y el certificado `CN=SkinMarket Pro, O=SkinMarket Pro, C=CL`. Se instaló el APK en el emulador y se verificaron el catálogo de 24 skins y el acceso como cliente demo con Wi-Fi y datos móviles desactivados.

La carpeta local de entrega incluye `SkinMarket-Android-release.apk` y el informe `Verificacion-firma-release.txt`.

## Resultados del 23 de noviembre de 2026

| Verificación | Resultado |
| --- | --- |
| APK debug | Compilado correctamente |
| Pruebas unitarias | 59 aprobadas |
| Android 15 / API 35 con Wi-Fi y datos móviles desactivados | 9 aprobadas y 1 omitida, correspondiente al modo conectado |
| Android Lint | 0 errores y 27 advertencias |

## Demo local

La suite actual incluye 59 pruebas unitarias. Trece comprueban específicamente el catálogo inicial, las cuentas demo, el registro local, los permisos de cliente y ADMIN, la compra, las restricciones de stock y saldo, la persistencia y el rechazo de una operación si falla el almacenamiento.

DemoJourneyTest recorre el mercado y los filtros del catálogo local. Inicia sesión como cliente, compra una skin, consulta el inventario y el historial, y cambia a ADMIN para abrir el panel. Se ejecuta con Wi‑Fi y datos móviles desactivados. BackendJourneyTest requiere el modo conectado.

## Pruebas unitarias

- ValidationTest: dieciocho casos de registro/login, nombres, correo, longitud UTF-8 de contraseña, precios, stock, imágenes, búsqueda y URL del servidor.
- CatalogTest: once casos de filtros combinados, orden, precio, totales decimales exactos, conversión CLP y acceso administrativo.
- ApiClientTest: nueve casos con MockWebServer; cabecera de seguridad, Bearer, login, renovación de sesión, límite de reintento, cookie, cierre e imágenes.
- RepositoryTest: cinco casos de catálogo/caché, consulta sin conexión, restricciones de sesión/rol y conservación de la clave de compra al perder una respuesta.
- AuthViewModelTest: tres casos de errores por campo, estado de formulario y borrado de contraseña tras login válido.

## Dispositivo

- LocalDatabaseTest: cinco casos de compatibilidad de Room, preferencias, caché por servidor y cifrado/lectura del refresh con Android Keystore.
- ScreensTest: tres casos de callbacks del login, errores de registro y carrito sin sesión.
- BackendJourneyTest: recorre registro, catálogo, carrito, compra, inventario e historial. Inicia sesión por separado en la API con esa misma cuenta y comprueba el pedido. Crea una cuenta QA y una compra virtual.

## Reproducir

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
.\gradlew.bat lintDebug
```

Las pruebas de dispositivo requieren un emulador o teléfono. La prueba del modo conectado requiere también la API activa. Los informes HTML se generan en app/build/reports y se copian a docs/informes. El script scripts/preparar_entrega.py exporta las capturas a docs/capturas.

## Alcance

Se probó en un emulador API 35; el mínimo declarado es API 26. No se ha probado una matriz de teléfonos físicos ni se ha publicado en Google Play. El APK entregado es debug, firmado con el certificado de desarrollo de Android. La conexión pública HTTPS se configurará cuando se despliegue el backend.
