# MTickets – Backend (2 microservicios Spring Boot)

| Servicio | Puerto | Responsabilidad |
|---|---|---|
| `usuarios-service` | 8081 | Usuarios, roles, login y emisión del JWT |
| `tickets-service`  | 8082 | Tickets, estados, comentarios, fotos y catálogos (categorías / ubicaciones) |

```
App Android ──login──▶ usuarios-service (8081) ──▶ BD usuarios
     │  JWT
     └──────────────▶ tickets-service (8082) ──▶ BD tickets + carpeta de fotos
                              │
                              └─ GET /api/usuarios/{id} (con el mismo JWT) para validar al responsable
```

- Cada servicio tiene **su propia base de datos**. `tickets-service` no lee la base de usuarios: valida el JWT con el secreto compartido y, solo al asignar un responsable, le pregunta a `usuarios-service`.
- El JWT lleva `id`, `rol`, `nombre` y `cargo`. `tickets-service` guarda una copia del nombre del solicitante y del responsable en cada ticket.
- Las reglas de negocio se aplican en el servidor; la app Android solo las consume.
- Roles: `SOLICITANTE`, `RESPONSABLE` y `ADMINISTRADOR`.

## Versiones
| | |
|---|---|
| Spring Boot | 4.0.6 (Spring Framework 7, Spring Security 7, Hibernate 7) |
| Java | 21 |
| Maven | Wrapper incluido (`./mvnw`) |
| JWT | `nimbus-jose-jwt` 10.0.2 (HS256) |
| Docker | `maven:3.9-eclipse-temurin-21` → `eclipse-temurin:21-jre-alpine` |
| Base de datos | PostgreSQL (H2 en memoria solo para pruebas rápidas) |

## Requisitos
JDK 21 (Maven no hace falta: usa `./mvnw`) o solo Docker.

## Opción A: sin Docker (H2 en memoria)
`JWT_SECRET` es obligatorio (mínimo 32 caracteres, el mismo en los dos servicios). En dos terminales:
```bash
export JWT_SECRET="$(openssl rand -base64 48)"  
cd usuarios-service && ./mvnw spring-boot:run
cd tickets-service  && ./mvnw spring-boot:run    
```
En Windows se usa `mvnw spring-boot:run`. Los datos se pierden al reiniciar: es solo para probar.

## Opción B: Docker + PostgreSQL
```bash
cp .env.example .env     
docker compose up --build
```

## Despliegue en Render
Los dos servicios están desplegados en Render (plan gratuito, se duermen por inactividad; la primera petición puede tardar hasta un minuto):
- usuarios: `https://appmoviles.onrender.com`
- tickets: `https://appmoviles-spring.onrender.com`

Cada uno usa su propia base PostgreSQL y las variables de entorno de la tabla de más abajo (`PORT` lo entrega Render).

## Pruebas unitarias
```bash
cd usuarios-service && ./mvnw test
cd tickets-service  && ./mvnw test
```
Cubren la lógica de usuarios (`UsuarioService`), el JWT, los tickets y sus transiciones de estado, la eliminación y los catálogos.

## Usuarios de demostración (`APP_SEED=true`, clave `123456`)
`ti@mpaz.test` (administrador), `luis@mpaz.test` y `marta@mpaz.test` (responsables), `andrea@mpaz.test`, `jorge@mpaz.test` y `paula@mpaz.test` (solicitantes).
**En producción use `APP_SEED=false` y cree usuarios reales.**

## usuarios-service

| Método | Ruta | Quién | Descripción |
|---|---|---|---|
| POST | `/api/auth/login` | público | `{correo, password}` → `{token, tipo, usuario}` |
| GET | `/api/usuarios/me` | autenticado | Mis datos |
| PUT | `/api/usuarios/me/password` | autenticado | `{actual, nueva}` |
| GET | `/api/usuarios/responsables` | autenticado | Administradores y responsables activos (para el selector) |
| GET | `/api/usuarios/{id}` | autenticado | Vista pública, sin correo |
| GET | `/api/usuarios?rol=` | administrador | Lista completa |
| POST | `/api/usuarios` | administrador | Crear usuario |
| PUT | `/api/usuarios/{id}` | administrador | Editar, activar/desactivar, cambiar rol o clave |

## tickets-service

Todas las rutas requieren `Authorization: Bearer <token>`.

| Método | Ruta | Quién | Descripción |
|---|---|---|---|
| GET | `/api/catalogos/categorias` · `/ubicaciones` | todos | Listas |
| POST | `/api/catalogos/categorias` · `/ubicaciones` | administrador | `{nombre}` |
| PUT · DELETE | `/api/catalogos/categorias/{id}` · `/ubicaciones/{id}` | administrador | Editar / eliminar |
| POST | `/api/tickets` | solicitante | Crear ticket |
| GET | `/api/tickets` | todos | Lista. Cada rol ve solo lo suyo (el administrador ve todo). Filtros: `estado, prioridad, categoriaId, ubicacionId, periodo (HOY\|SIETE_DIAS\|TREINTA_DIAS), q` |
| GET | `/api/tickets/resumen` | administrador | Cantidad por estado |
| GET | `/api/tickets/{id}` | participantes | Ticket + comentarios + historial + evidencias |
| PUT | `/api/tickets/{id}/gestion` | administrador | `{categoriaId, prioridad, responsableId, estado}` |
| DELETE | `/api/tickets/{id}` | administrador | Elimina el ticket (204) |
| POST | `/api/tickets/{id}/iniciar` | responsable asignado | Asignado → En proceso |
| POST | `/api/tickets/{id}/materiales` | responsable asignado | `{texto}` |
| POST | `/api/tickets/{id}/solucion` | responsable asignado | `{acciones}` → Solucionado |
| POST | `/api/tickets/{id}/devolver` | responsable asignado | `{motivo}` → vuelve a Revisado, sin responsable |
| POST | `/api/tickets/{id}/cancelar` | solicitante (Pendiente/Revisado) o administrador | `{motivo}` |
| POST | `/api/tickets/{id}/confirmar` | solicitante | Solucionado → Cerrado |
| POST | `/api/tickets/{id}/rechazar` | solicitante | `{motivo}` → vuelve a En proceso |
| POST | `/api/tickets/{id}/comentarios` | participantes | `{texto}` |
| POST | `/api/tickets/{id}/evidencias` | solicitante (`PROBLEMA`) / responsable (`SOLUCION`) | multipart: `tipo`, `archivo` (JPEG, PNG o WebP, máx. 8 MB, 4 por tipo) |
| GET | `/api/evidencias/{id}/archivo` | participantes | Descarga la foto |

Flujo de estados: `PENDIENTE → REVISADO → ASIGNADO → EN_PROCESO → SOLUCIONADO → CERRADO`, con `CANCELADO` como salida y la posibilidad de volver de `SOLUCIONADO` a `EN_PROCESO` o devolver a `REVISADO`.

Errores: JSON `{status, error, fecha}` con 400 (datos inválidos), 401 (sin token o vencido), 403 (sin permiso), 404, 409 (estado no permite la operación) o 503 (usuarios-service caído al asignar).

## Ejemplo rápido
```bash
TOKEN=$(curl -s localhost:8081/api/auth/login -H 'Content-Type: application/json' \
  -d '{"correo":"andrea@mpaz.test","password":"123456"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

curl -s localhost:8082/api/tickets -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"titulo":"Proyector no enciende","descripcion":"Sala 12, no da imagen desde ayer","categoriaId":4,"ubicacionId":1}'

curl -s localhost:8082/api/tickets/1/evidencias -H "Authorization: Bearer $TOKEN" \
  -F tipo=PROBLEMA -F archivo=@foto.jpg
```

## Variables de entorno

| Variable | Servicio | Por defecto |
|---|---|---|
| `PORT` | ambos | 8081 (usuarios) / 8082 (tickets) |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | ambos | H2 en memoria |
| `DB_POOL_SIZE`, `DB_MAX_LIFETIME_MS` | ambos | 5 / 240000 |
| `DDL_AUTO` | ambos | update |
| `JWT_SECRET` | ambos (**iguales**) | **obligatorio**, mínimo 32 caracteres |
| `JWT_HORAS` | ambos | 8 |
| `APP_SEED` | usuarios | true |
| `USUARIOS_URL` | tickets | http://localhost:8081 |
| `STORAGE_DIR` | tickets | ./uploads |
| `APP_ZONA` | tickets | America/Santiago |

## Conectar la app Android
- La app usa por defecto los servicios de Render (`network/ApiConfig.kt`).
- Para probar contra un backend local use `http://10.0.2.2:8081/` y `http://10.0.2.2:8082/` en el emulador (o la IP del equipo en un teléfono real).
- Con HTTP simple hay que permitir tráfico no cifrado en `network_security_config`. Para uso real, ponga los servicios detrás de HTTPS.
- La app guarda el token en `SharedPreferences` privadas y lo envía en `Authorization: Bearer`. Las fechas llegan en ISO-8601 (UTC).
- Para mostrar las fotos hay que descargarlas enviando el mismo encabezado `Authorization`.

## Limitaciones conocidas
- `ddl-auto: update` crea las tablas solas; para producción conviene Flyway.
- Un token sigue siendo válido hasta que vence aunque desactiven al usuario (8 h por defecto, `JWT_HORAS`).
- No hay límite de intentos de login ni "olvidé mi contraseña".
- El tipo de imagen se valida por el `Content-Type` declarado, no por el contenido.
- No hay notificaciones push.
- No hay API gateway: la app habla directamente con cada servicio.
