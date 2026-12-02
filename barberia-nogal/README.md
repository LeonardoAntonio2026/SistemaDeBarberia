# Barbería Nogal · Prototipo funcional

Prototipo navegable del **Sistema gestor de citas** basado en el SRS (RF-01 a RF-24) y en las pantallas de Figma.
Es HTML + CSS + JavaScript sin dependencias y **no necesita servidor**.

## Cómo abrirlo

**Opción 1. Directo:** doble clic en `index.html` (Chrome, Edge o Firefox).

**Opción 2. En Tomcat (ya funciona tal cual):**
1. Copia la carpeta `barberia-nogal` a `TOMCAT/webapps/`.
2. Arranca Tomcat y abre `http://localhost:8080/barberia-nogal/`.

Los datos se guardan en el `localStorage` del navegador. El enlace **"Restablecer datos demo"** del pie de página vuelve a cargar los datos de ejemplo.

## Cuentas de demostración

| Rol | Correo | Contraseña |
|---|---|---|
| Cliente | cliente@nogal.com | Cliente123 |
| Barbero | luis@nogal.com (también marco@ y diego@) | Barbero123 |
| Administrador | admin@nogal.com | Admin123 |
| Cuenta inactiva (para probar RF-02/RF-13) | inactivo@nogal.com | Cliente123 |

En la pantalla de inicio de sesión hay un desplegable que llena estos datos con un clic.
Las citas de ejemplo se generan **en fechas relativas a hoy**, así el demo siempre tiene citas pasadas, de hoy y futuras.

## Qué cubre

| Rol | Pantallas | Requerimientos |
|---|---|---|
| Cliente | Inicio de sesión, registro, verificación de correo (simulada), recuperar contraseña, página de inicio, agendar (servicio → día → hora → resumen → confirmación), mis citas (próximas/pasadas, paginado), reprogramar, cancelar | RF-01 a RF-07 |
| Barbero | Mi agenda (día y semana, canceladas con filtro, bloqueos en gris, línea de "ahora"), detalle de cita, registrar resultado, mi horario (solo lectura) | RF-21 a RF-24 |
| Administrador | Citas (filtros + paginado), detalle con historial, cancelar con motivo, reasignar barbero, corregir resultado; usuarios (buscar, filtrar, registrar, editar, habilitar/deshabilitar); servicios; horarios + servicios por barbero; bloqueos con detección de choques | RF-10 a RF-20 |

Reglas implementadas (todas en `js/store.js`): disponibilidad por barbero activo + servicio + horario + bloqueos + citas; asignación automática; sin traslapes del cliente; anticipación mínima de 2 h para cancelar/reprogramar; resultado solo desde la hora de inicio y hasta fin del día; correo único; nombre de servicio único; duración entera positiva; no se bloquean fechas pasadas; un admin no puede deshabilitarse; barbero con citas futuras no se puede deshabilitar ni cambiar de rol sin reasignarlas; avisos de citas fuera de horario; sesión que expira por inactividad; límite de intentos de login; tema claro/oscuro; responsivo.

## Decisiones que tomé y conviene validar con el equipo

El SRS no las define, así que dejé un valor razonable:

- **Criterio de asignación de barbero** (RF-04 dice "ver abajo" pero no está): se asigna el barbero libre **con menos citas ese día**; si empatan, el de menor id. Está en `elegirBarbero()`.
- **RF-16** (asignar servicios a un barbero) se menciona en RF-11 pero no existe en el documento. Lo puse dentro de la pantalla **Horarios**.
- Horarios ofrecidos cada **30 min**; se puede agendar hasta **60 días** adelante.
- Expiración de sesión por inactividad: cliente 30 min, admin 60 min, barbero 12 h.
- En el diseño de "Crea tu cuenta" el botón dice "Iniciar sesión" y el enlace "¿No tienes una cuenta?". Lo cambié a "Crear cuenta" / "¿Ya tienes una cuenta?".
- Precios y datos de contacto son de ejemplo (`[Dirección de la barbería]`).
- El logo está recortado de la captura de Figma. Reemplaza `assets/logo.png` por el archivo original del cliente para mejor calidad.

## Estructura

```
index.html            Punto de entrada (una sola página, rutas con #)
css/styles.css        Paleta, tipografía y componentes (variables CSS)
js/util.js            Fechas, horas, escape de HTML
js/store.js           "Backend" simulado: datos + TODAS las reglas de negocio
js/ui.js              Header por rol, toasts, modales, paginación
js/views/auth.js      Login, registro, verificación, recuperar, inicio
js/views/cliente.js   Agendar / reprogramar, mis citas
js/views/barbero.js   Agenda día/semana, detalle, horario
js/views/admin.js     Citas, usuarios, servicios, horarios, bloqueos
js/app.js             Enrutador y control de acceso por rol
sql/esquema_oracle.sql  Borrador de tablas para la versión con Oracle
```

## Cómo pasar a Tomcat + Oracle

La idea es que **las vistas casi no cambien**: cada función pública de `Store` se vuelve un endpoint.

1. Crea el proyecto web (Maven, `war`) y copia `index.html`, `css/`, `js/` y `assets/` a `src/main/webapp/`.
2. Ejecuta `sql/esquema_oracle.sql` en Oracle.
3. Crea DAOs (JDBC con `PreparedStatement` siempre, nunca concatenar SQL) y Servlets que repliquen la lógica de `store.js`:

| Función en `store.js` | Endpoint sugerido |
|---|---|
| `login`, `logout`, `registrar`, `verificarCorreo` | `POST /api/auth/login`, `/logout`, `/registro`, `GET /api/auth/verificar?token=` |
| `slotsDisponibles`, `diasDisponibles` | `GET /api/disponibilidad?servicio=&fecha=` / `?servicio=&mes=` |
| `agendar`, `reprogramar`, `cancelarCliente`, `citasCliente` | `POST /api/citas`, `PUT /api/citas/{id}`, `POST /api/citas/{id}/cancelar`, `GET /api/mis-citas` |
| `citasBarbero`, `registrarResultado` | `GET /api/agenda?desde=&hasta=`, `POST /api/citas/{id}/resultado` |
| `cancelarAdmin`, `barberosParaReasignar`, `reasignar` | `POST /api/admin/citas/{id}/cancelar`, `GET .../reasignables`, `POST .../reasignar` |
| `crearUsuario`, `editarUsuario`, `cambiarEstado` | `POST/PUT /api/admin/usuarios`, `POST /api/admin/usuarios/{id}/estado` |
| `guardarServicio`, `guardarHorario`, `crearBloqueo`, `eliminarBloqueo` | `/api/admin/servicios`, `/api/admin/horarios/{barbero}`, `/api/admin/bloqueos` |

4. Cambia en las vistas `Store.x(...)` por `await fetch('/api/...')`. La sesión pasa a `HttpSession` y las contraseñas se guardan con hash (BCrypt).
5. Importante para RF-04 ("si el horario fue tomado mientras confirmaba"): en Oracle valida dentro de una transacción con `SELECT ... FOR UPDATE` sobre el barbero, o con una restricción, para que dos clientes no tomen el mismo espacio.

Si prefieren JSP en lugar de una SPA, cada vista de `js/views/` corresponde 1 a 1 con una página: el HTML que arma cada función es la base del `.jsp`.
