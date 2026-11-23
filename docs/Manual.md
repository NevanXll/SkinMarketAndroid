# Uso de SkinMarket Android

## Presentación sin Internet

La app abre en DEMO LOCAL · SIN SERVIDOR. No hace falta encender el PC ni iniciar Docker. Muestra el catálogo incluido y entra desde Perfil con Cliente demo o Admin demo. Las cuentas son cliente@skinmarket.cl / Cliente123 y admin@skinmarket.cl / Admin123. Registrar otra cuenta también funciona localmente.

Como cliente: filtra skins, añade al carrito, compra y revisa Inventario. Como ADMIN: abre Perfil > Administración para gestionar productos y usuarios. Los cambios permanecen al cerrar y reabrir. La demo y sus compras son académicas y no se sincronizan con la web.

[Catálogo local](capturas/00-demo-catalogo.png) · [Inventario del cliente](capturas/01-demo-inventario.png) · [Panel de administrador](capturas/02-demo-admin.png)

## Preparar el modo conectado

Iniciar el backend del proyecto web. En Perfil > Ajustes avanzados, configurar la URL. El emulador usa 10.0.2.2:8080 y un teléfono con USB y adb reverse usa 127.0.0.1:8080. En este modo puedes entrar con la misma cuenta de la web.

## Mercado

Mercado abre el catálogo y muestra las skins destacadas primero. Permite buscar por nombre, elegir categoría y filtrar por rareza, colección, exterior y rango de precios en USD. Toca una tarjeta para ver la imagen, el precio y el stock de la skin.

## Registro y login

Abrir Perfil > Iniciar sesión / Registrarse. Para registrarse se necesita nombre de tres caracteres como mínimo, correo con dominio válido y contraseña de al menos seis caracteres y hasta 72 bytes UTF-8. Los errores aparecen bajo el campo. En modo demo la cuenta queda en el teléfono. En modo conectado se crea en el servidor.

![Acceso](capturas/03-demo-acceso.png)

## Carrito

Añadir incorpora la skin al carrito. En Carrito se puede aumentar, reducir o quitar unidades y consultar el total y el saldo virtual. El repositorio comprueba saldo y stock al confirmar la compra.

## Inventario y compras

Inventario muestra las skins adquiridas. La pestaña Compras muestra los pedidos, sus artículos, fecha y total.

![Historial de compras](capturas/06-demo-compras.png)

## Perfil

Elige USD o CLP y ajusta el tema. La recarga añade saldo virtual a la cuenta.

## Administración

Una cuenta ADMIN ve el acceso Administración desde Perfil. Resumen agrega ventas, stock por categoría, productos más vendidos y últimas compras. Productos permite crear, editar y eliminar; Usuarios permite crear, editar, bloquear, desbloquear y eliminar cuentas sin pedidos. Las acciones de eliminación o bloqueo piden confirmación. El servidor rechaza retirar el propio rol, bloquearse, eliminarse o romper la integridad del historial.

## Pérdida de conexión con el servidor

Si ya se descargó un catálogo, se puede consultar su copia en Room. Un aviso identifica que no está actualizado. Registro, login, recarga, administración y compras necesitan la API activa. Al recuperar conexión, usar Actualizar. La app conserva la clave de una compra incierta para que su reintento no genere otro cargo en el servidor.
