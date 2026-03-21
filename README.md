# Nuba Backend

Backend REST de Nuba construido con Java 21, Spring Boot 3 y JPA. El servicio expone APIs autenticadas para:

- identificar al usuario autenticado;
- consultar y actualizar su configuración de trabajo;
- definir objetivos diarios de trabajo;
- iniciar sesiones de trabajo;
- validar JWTs emitidos por Clerk y, en entorno local, generar tokens de desarrollo.

## Estado actual

El proyecto está organizado por capas clásicas:

- `controller`: endpoints HTTP.
- `service`: reglas de negocio y coordinación de casos de uso.
- `repository`: acceso a persistencia con Spring Data JPA.
- `entity`: modelo persistente del dominio.
- `dto`: contratos de entrada y salida del API.
- `mapper`: transformación entre entidades y DTOs.
- `security`: autenticación/autorización y extracción del usuario autenticado.
- `configuration`: propiedades y beans transversales.
- `exception`: jerarquía de errores y traducción a respuestas JSON.

## Dominio funcional

### Usuario

El backend no trabaja directamente sobre el JWT de Clerk como modelo de negocio. Cuando un usuario autenticado accede por primera vez:

1. se extrae su identidad desde el token;
2. se busca un `AppUser` interno por `clerkUserId`;
3. si no existe, se crea;
4. se garantizan sus registros dependientes por defecto:
   - `UserWorkSettings`
   - `NotificationSettings`
   - `UserDailyGoal` para los siete días de la semana

Ese flujo lo resuelven `CurrentAppUserService` y `UserBootstrapService`.

### Configuración del usuario

La configuración expuesta hoy se reparte en dos piezas:

- `UserWorkSettings`: preferencias que afectan reglas de tiempo de trabajo.
- `UserDailyGoal`: minutos objetivo por día de la semana.

La API permite:

- consultar el perfil actual;
- consultar y actualizar la configuración base;
- consultar y actualizar los objetivos diarios.

### Sesiones de trabajo

Una `WorkSession` representa una jornada iniciada por un usuario en una fecha de negocio concreta. Al iniciar una sesión:

1. se verifica que el usuario no tenga otra sesión abierta;
2. se calcula la fecha de negocio con la zona horaria configurada como zona de negocio;
3. se resuelve el objetivo de minutos del día;
4. se crea la sesión con estado `ACTIVE`.

El objetivo del día lo calcula `WorkTargetService`, que devuelve `0` en fines de semana o días especiales del calendario.

## Endpoints disponibles

### Salud

- `GET /health`

Respuesta esperada:

```json
{
  "status": "UP"
}
```

### Usuario autenticado

- `GET /api/me`
- `GET /api/me/settings`
- `PUT /api/me/settings`
- `GET /api/me/daily-goals`
- `PUT /api/me/daily-goals`

### Sesiones de trabajo

- `POST /api/work-sessions/start`

### Utilidad local

Disponible solo con perfil `local`:

- `GET /dev/auth/token`

Sirve para obtener un JWT de desarrollo y probar el backend sin frontend.

### Documentación interactiva

- `GET /v3/api-docs`
- `GET /swagger-ui.html`

Swagger UI queda disponible para explorar y probar el API. Los endpoints autenticados usan esquema `Bearer JWT`.

## Seguridad

La aplicación funciona como resource server stateless.

- Fuera del perfil `local`, los JWT se validan con Clerk usando `CLERK_ISSUER_URI` o `CLERK_JWK_SET_URI`.
- En perfil `local`, se habilita además un flujo de firma HMAC para emitir y validar tokens locales.
- `/health` y `/dev/auth/token` están permitidos sin autenticación.
- `/api/**` requiere autenticación.

## Configuración

La aplicación importa variables desde `.env` mediante:

```yaml
spring.config.import=optional:file:.env[.properties]
```

Variables importantes:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `CLERK_ISSUER_URI`
- `CLERK_JWK_SET_URI`

Propiedades propias:

- `nuba.defaults.business-time-zone`
- `nuba.defaults.default-weekday-goal-minutes`
- `nuba.defaults.default-weekend-goal-minutes`
- `nuba.defaults.same-hours-each-day-by-default`
- `nuba.security.jwt.issuer-uri`
- `nuba.security.jwt.jwk-set-uri`
- `nuba.security.local-dev.*` en perfil `local`

## Arranque local

### Requisitos

- Java 21
- Maven Wrapper incluido
- PostgreSQL accesible con las credenciales de `.env`

### Ejecutar

```bash
./mvnw spring-boot:run
```

Con perfil local:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

## Tests

La suite combina:

- tests unitarios de servicios;
- tests de seguridad;
- tests de integración de controladores;
- configuración de soporte para reloj fijo y JWTs de prueba.

Ejecución:

```bash
./mvnw test
```

## Convenciones útiles

- El tiempo del sistema se inyecta con `Clock` para facilitar tests deterministas.
- La zona de negocio se expone como bean `ZoneId`.
- Los errores del API se devuelven siempre como `ErrorResponse`.
- El orden de los objetivos diarios sigue ISO-8601: lunes `1` a domingo `7`.
- Lombok está habilitado en el `pom.xml`, pero se usa de forma conservadora:
  - `@RequiredArgsConstructor` en servicios, controladores y componentes con dependencias finales.
  - `@Getter` y constructor protegido en entidades JPA.
  - `@Getter/@Setter` solo en clases `@ConfigurationProperties`.
  - se evita `@Data` en entidades para no exponer `equals`, `hashCode`, `toString` o setters globales con efectos no deseados.

## Próximos huecos funcionales detectados

Aunque esta documentación ya cubre la base, el código refleja entidades preparadas para más casos de uso que todavía no están expuestos por API, por ejemplo:

- pausas (`BreakSession`);
- edición manual (`ManualEditLog`);
- gestión avanzada del ciclo de vida de `WorkSession`;
- administración de festivos (`CalendarSpecialDay`).

Eso conviene tenerlo en cuenta al ampliar el servicio o al escribir documentación funcional más detallada.
