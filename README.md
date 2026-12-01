# Sistema de Gestión de Reservas de Eventos con Tickets

Microservicio Java 17 con Spring Boot 3.2.12, Maven, JPA, H2 en memoria, Microsoft Entra ID y AWS S3.

## Compilar y ejecutar

Con JDK 17 y Maven 3.6.3 o posterior:

```bash
mvn clean package
```

Para ejecutar el JAR directamente, completa la plantilla y exporta la configuración en la misma terminal:

```bash
cp .env.example .env
# Edita .env antes de continuar
set -a
. ./.env
set +a
java -jar target/sistema-tickets-cloud.jar
```

Con Docker y Docker Compose, completa `.env` y ejecuta desde la raíz del proyecto:

```bash
docker compose up --build
```

La API queda en `http://localhost:8080`. H2 crea el esquema al iniciar y sus filas se pierden al reiniciar el proceso. Los comprobantes permanecen en S3 hasta que se eliminen. Detén el contenedor con `docker compose down`.

## Variables y acceso

| Variable | Valor |
| --- | --- |
| `AZURE_ISSUER_URI` | `https://login.microsoftonline.com/<TENANT_ID>/v2.0` del tenant que emite el token. |
| `AZURE_AUDIENCE` | ID de aplicación (cliente) del registro de la **API** para tokens v2. Debe coincidir con `aud`. |
| `AWS_S3_BUCKET` | Nombre del bucket existente. |
| `AWS_REGION` | Región de ese bucket. El valor por defecto es `us-east-1`. |
| `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_SESSION_TOKEN` | Los tres valores de una misma sesión de AWS Academy. Renuévalos al vencer y recrea el contenedor con `docker compose up -d --force-recreate`. |
| `CORS_ALLOWED_ORIGIN_PATTERNS` | Opcional. Patrones separados por comas. Por defecto permite orígenes de pruebas en localhost y 127.0.0.1. |

En Entra ID, expón un permiso delegado en el registro de la API, por ejemplo `Tickets.Access`, y configura `api.requestedAccessTokenVersion` en `2` en el manifiesto de la aplicación. En el registro del cliente de pruebas, concede ese permiso, configura su URI de redirección para Postman y usa Authorization Code con PKCE. Solicita el alcance `api://<ID_APLICACION_API>/Tickets.Access` si usas el URI de aplicación predeterminado. Utiliza el **access token** emitido para esta API en la pestaña Authorization de Postman. El backend verifica firma, emisor, vigencia y audiencia. Cualquier token aceptado para esta API puede operar sobre todos los tickets. El parámetro `usuario` es un filtro de búsqueda.

Mantén el bucket privado. La identidad de ejecución necesita `s3:PutObject`, `s3:GetObject` y `s3:DeleteObject` sobre `arn:aws:s3:::<BUCKET>/tickets/*`. Si EC2 aporta un perfil de instancia, elimina del `.env` las tres variables de credenciales y conserva la región. El contenedor necesita acceso a IMDSv2 para obtener las credenciales del rol. En redes Docker bridge, el límite de saltos de IMDSv2 debe permitir ese acceso, normalmente con un valor de 2.

### API Gateway y EC2

Publica las rutas con una **HTTP API** de API Gateway y una integración HTTP proxy. Para mantener EC2 en red privada, usa un VPC Link hacia un Network Load Balancer interno con EC2 como destino en el puerto 8080. Registra la ruta `ANY /api/{proxy+}` y conserva el encabezado `Authorization` para que el backend valide el token. Si la integración privada añade el nombre de la etapa al inicio de la ruta, sobrescribe la ruta de integración con `$request.path`.

Puedes habilitar también el autorizador JWT en API Gateway con el mismo emisor y audiencia. Para un cliente web, configura CORS en la HTTP API para el origen de ese cliente y permite `Authorization` y `Content-Type`. Las solicitudes preflight deben poder completarse sin un JWT. Cuando actives CORS en API Gateway, incluye `Content-Disposition` en los encabezados expuestos si el cliente descarga el comprobante.

## Probar con Postman

Crea las variables `baseUrl` (por ejemplo, `http://localhost:8080`) y `accessToken`. Selecciona **Bearer Token** con valor `{{accessToken}}` en cada solicitud o configura la autorización una vez en la colección. Para las solicitudes con cuerpo, elige **Body → raw → JSON**.

### 1. Generar ticket

`POST {{baseUrl}}/api/tickets`

```json
{
  "nombreEvento": "Festival de Jazz",
  "usuarioEmail": "ana@example.com",
  "asiento": "A-10",
  "precio": 25000
}
```

Devuelve `201 Created`. Copia el campo `id` a la variable `ticketId` de Postman. El servidor genera `codigoTicket` y `fechaReserva` en UTC y asigna el estado `ACTIVO`.

### 2. Subir el ticket a S3

`POST {{baseUrl}}/api/tickets/{{ticketId}}/s3` sin cuerpo.

Ejemplo de respuesta `200 OK`:

```json
{
  "id": 1,
  "s3Url": "tickets/53b84fab-2b87-465a-8d15-7f44e4fb394f.json",
  "descargaS3": "/api/tickets/1/descargar-s3"
}
```

`s3Url` es la clave del objeto privado. Repetir el POST sobre el mismo ticket reemplaza el JSON anterior con los datos actuales.

### 3. Consultar y descargar

`GET {{baseUrl}}/api/tickets/buscar` sin cuerpo. En la pestaña **Params** puedes agregar `usuario=ana@example.com`, `evento=Festival de Jazz` o ambos. Los filtros buscan coincidencias completas, sin distinguir mayúsculas. Con ambos parámetros se aplican ambos filtros. Si los omites, devuelve todos los tickets.

Ejemplo de respuesta `200 OK` después de la subida:

```json
[
  {
    "id": 1,
    "codigoTicket": "53b84fab-2b87-465a-8d15-7f44e4fb394f",
    "nombreEvento": "Festival de Jazz",
    "usuarioEmail": "ana@example.com",
    "asiento": "A-10",
    "precio": 25000.0,
    "fechaReserva": "2026-11-30T12:34:56",
    "estado": "ACTIVO",
    "s3Url": "tickets/53b84fab-2b87-465a-8d15-7f44e4fb394f.json",
    "descargaS3": "/api/tickets/1/descargar-s3"
  }
]
```

`GET {{baseUrl}}/api/tickets/{{ticketId}}/descargar-s3` sin cuerpo. Usa **Send and Download** en Postman. La respuesta es un archivo JSON con `Content-Disposition: attachment`. Si el ticket aún carece de comprobante, recibes `404`.

Ejemplo del contenido descargado:

```json
{
  "id": 1,
  "codigoTicket": "53b84fab-2b87-465a-8d15-7f44e4fb394f",
  "nombreEvento": "Festival de Jazz",
  "usuarioEmail": "ana@example.com",
  "asiento": "A-10",
  "precio": 25000.0,
  "fechaReserva": "2026-11-30T12:34:56",
  "estado": "ACTIVO"
}
```

### 4. Modificar un ticket

`PUT {{baseUrl}}/api/tickets/{{ticketId}}`

```json
{
  "nombreEvento": "Festival de Jazz",
  "asiento": "B-12",
  "precio": 28000,
  "estado": "CANCELADO"
}
```

Devuelve `200 OK` con el ticket actualizado. Envía los cuatro campos editables. Los estados admitidos son `ACTIVO` y `CANCELADO`. Para actualizar el comprobante, ejecuta de nuevo el POST de S3.

### 5. Eliminar un ticket

`DELETE {{baseUrl}}/api/tickets/{{ticketId}}` sin cuerpo. Devuelve `204 No Content` y elimina el comprobante asociado antes de borrar la fila. Si S3 devuelve un error, la fila se conserva para reintentar. Si el bucket tiene versionado, S3 conserva las versiones anteriores de acuerdo con su configuración. Ejecuta primero la consulta de estadísticas si deseas ver el ticket en el reporte.

### 6. Consultar estadísticas por evento

`GET {{baseUrl}}/api/tickets/estadisticas` sin cuerpo. Ejemplo con un ticket activo y otro cancelado:

```json
[
  {
    "nombreEvento": "Festival de Jazz",
    "totalTickets": 2,
    "ingresosTotales": 53000.0,
    "desglosePorEstado": {
      "ACTIVO": 1,
      "CANCELADO": 1
    }
  }
]
```

El reporte agrupa por el nombre exacto almacenado. `totalTickets` y `SUM(precio)` cuentan todos los estados, incluidos los cancelados. `ingresosTotales` representa esa suma y el desglose incluye los estados presentes en el evento.

## Errores y consistencia

Las solicitudes con datos incorrectos devuelven `400`, los tokens ausentes o inválidos devuelven `401` y los tickets o comprobantes inexistentes devuelven `404`. Si falla una operación remota de S3, el servicio devuelve `502`.

H2 y S3 confirman sus operaciones por separado. Si hay una interrupción entre una escritura en S3 y el commit de H2, reintentar el POST para ese ticket usa la misma clave. Si hay una interrupción entre un borrado en S3 y el commit en H2, reintentar el DELETE vuelve a borrar esa misma clave.
