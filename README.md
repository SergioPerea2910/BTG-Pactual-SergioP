# BTG Fondos - Prueba Tecnica

Proyecto que resuelve la parte 1 de la prueba tecnica con Spring Boot, Angular y MongoDB, e incluye la documentacion de la parte 2 en SQL.

## Contenido

- `btg-fondos-backend`: API REST en Spring Boot
- `btg-fondos-frontend`: aplicacion Angular
- `infrastructure`: plantilla de AWS CloudFormation y guia de despliegue
- `parte2_sql.md`: solucion de la parte 2 en SQL

## Validacion contra el PDF

Parte 1:

- `Cumplido`: suscribirse a un fondo.
- `Cumplido`: cancelar la suscripcion a un fondo.
- `Cumplido`: consultar historial de transacciones.
- `Cumplido`: enviar notificacion por `EMAIL` o `SMS` segun preferencia.
- `Cumplido`: saldo inicial del cliente en `COP 500.000`.
- `Cumplido`: identificador unico por transaccion.
- `Cumplido`: validacion de monto minimo por fondo.
- `Cumplido`: retorno del saldo al cancelar.
- `Cumplido`: mensaje de saldo insuficiente.
- `Cumplido`: modelo de datos NoSQL.
- `Cumplido`: API REST con manejo de excepciones.
- `Cumplido`: pruebas unitarias.
- `Cumplido`: autenticacion, autorizacion por roles y contrasenas cifradas.
- `Cumplido`: despliegue del backend mediante AWS CloudFormation con documentacion.
- `Deseable, no obligatorio`: no toda la solucion vive 100% en AWS porque la base actual esta en MongoDB Atlas y el email esta configurado en modo demo con SES sandbox.

Parte 2:

- `Cumplido`: la consulta SQL y su explicacion quedaron documentadas en `parte2_sql.md`.

## Funcionalidad implementada

- apertura de fondos
- cancelacion de suscripciones
- historial de transacciones
- notificacion por email o SMS
- autenticacion JWT
- autorizacion por roles `USER`, `ADMIN` y `FUND_MANAGER`
- bootstrap de admin temporal con reemplazo por admin definitivo
- catalogo administrable de fondos
- documentacion Swagger

## Reglas de negocio

- saldo inicial del cliente: `COP 500.000`
- cada transaccion genera un identificador unico
- cada fondo valida su monto minimo
- al cancelar, el valor regresa al saldo del cliente
- si no hay saldo suficiente, la API responde:
  `No tiene saldo disponible para vincularse al fondo <Nombre del fondo>`

## Modelo de datos NoSQL

Coleccion `clients`:

- `id`
- `name`
- `email`
- `phoneNumber`
- `balance`
- `password`
- `role`
- `active`
- `bootstrapAdmin`
- `activeSubscriptions`

Coleccion `funds`:

- `id`
- `name`
- `minimumAmount`
- `category`

Coleccion `transactions`:

- `id`
- `clientId`
- `fundId`
- `fundName`
- `amount`
- `type`
- `notificationPreference`
- `timestamp`

## API principal

Publicos:

- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /swagger-ui/index.html`
- `GET /v3/api-docs`

Protegidos con JWT:

- `GET /api/funds`
- `GET /api/clients/me`
- `POST /api/subscriptions`
- `DELETE /api/subscriptions/{fundId}`
- `GET /api/subscriptions/history`

Administracion:

- `GET /api/admin/clients` solo `ADMIN`
- `GET /api/admin/transactions/{clientId}` solo `ADMIN`
- `POST /api/admin/bootstrap/setup` solo `ADMIN` temporal
- `POST /api/admin/users` solo `ADMIN`
- `GET /api/admin/funds` `ADMIN` o `FUND_MANAGER`
- `POST /api/admin/funds` `ADMIN` o `FUND_MANAGER`
- `PUT /api/admin/funds/{fundId}` `ADMIN` o `FUND_MANAGER`
- `DELETE /api/admin/funds/{fundId}` `ADMIN` o `FUND_MANAGER`

## Seguridad

- contrasenas cifradas con `BCrypt`
- autenticacion basada en `JWT`
- control de acceso por rol
- proteccion de endpoints sensibles
- respuestas de error unificadas en JSON
- configuracion sensible por variables de entorno
- usuarios desactivados no pueden seguir usando tokens emitidos previamente

## Roles del sistema

- `USER`: cliente final
- `ADMIN`: administracion interna y gestion de usuarios
- `FUND_MANAGER`: gestion del catalogo de fondos

## Bootstrap administrativo

- si defines `BTG_ADMIN_EMAIL` y `BTG_ADMIN_PASSWORD`, el sistema crea un `ADMIN` temporal
- si ya existe un `ADMIN` definitivo activo, el bootstrap no se recrea
- el admin temporal solo debe crear el administrador definitivo desde `/admin`
- cuando el nuevo admin queda creado, el usuario temporal se desactiva

## Swagger

- `Swagger UI`: `/swagger-ui/index.html`
- `OpenAPI JSON`: `/v3/api-docs`
- para probar endpoints protegidos desde Swagger debes autenticarte con `Bearer JWT`

## Notificaciones email en modo demo

- el backend puede enviar por `SMTP`, `AWS SES` o fallback por `SNS`
- para demo con SES se usa `AWS_SES_EMAIL_ENABLED=true`
- si la cuenta SES sigue en sandbox, solo funcionan identidades verificadas
- por eso el email por usuario en esta demo depende de direcciones verificadas previamente

## Ejecucion local

1. Copia `.env.example` a `.env`.
2. Ajusta las variables necesarias.
3. Backend:
   `cd btg-fondos-backend`
   `mvn test`
   `mvn spring-boot:run`
4. Frontend:
   `cd btg-fondos-frontend`
   `npm install`
   `npm run build`
   `npm start`

Tambien puedes usar:

`docker-compose up --build`

## Variables utiles

- `MONGODB_URI`
- `JWT_SECRET`
- `APP_CORS_ALLOWED_ORIGINS`
- `AWS_REGION`
- `AWS_SES_EMAIL_ENABLED`
- `AWS_SNS_EMAIL_TOPIC_ARN`
- `AWS_SNS_SMS_ENABLED`
- `MAIL_HOST`
- `MAIL_PORT`
- `MAIL_USERNAME`
- `MAIL_PASSWORD`
- `NOTIFICATION_EMAIL_FROM`
- `BTG_ADMIN_EMAIL`
- `BTG_ADMIN_PASSWORD`
- `BTG_ADMIN_NAME`
- `BTG_ADMIN_PHONE`

## Usuario semilla

- email: `sergio@example.com`
- password: `password123`

## Pruebas ejecutadas

Backend:

- `mvn verify` con `Java 21`
- `56` pruebas unitarias pasando
- cobertura backend medida con `JaCoCo`: `92.73%` de lineas sobre el alcance incluido en el check
- el build falla automaticamente si la cobertura baja de `80%`
- pruebas sobre servicios, controladores, seguridad, manejo global de errores, notificaciones y siembra inicial
- validacion automatizada de los fondos del PDF en `DataInitializerTest`
- se excluyen del calculo DTOs, modelos, repositorios y configuracion de infraestructura/seguridad que no aportan logica de negocio directa

Frontend:

- `npm run build`

## AWS

Plantilla principal:

- `infrastructure/cloudformation/backend-ec2.yml`

Guia de despliegue:

- `infrastructure/provisioning.md`

Con esto se cubre el requerimiento del PDF para desplegar el backend mediante AWS CloudFormation con documentacion incluida.

## Parte 2 - SQL

La solucion completa esta en:

- `parte2_sql.md`

Consulta principal:

```sql
SELECT DISTINCT c.nombre
FROM cliente c
JOIN inscripcion i
  ON i.idCliente = c.id
WHERE EXISTS (
  SELECT 1
  FROM disponibilidad d
  WHERE d.idProducto = i.idProducto
)
AND NOT EXISTS (
  SELECT 1
  FROM disponibilidad d
  WHERE d.idProducto = i.idProducto
    AND NOT EXISTS (
      SELECT 1
      FROM visitan v
      WHERE v.idCliente = c.id
        AND v.idSucursal = d.idSucursal
    )
);
```
