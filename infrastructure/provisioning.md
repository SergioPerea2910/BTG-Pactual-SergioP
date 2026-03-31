# Despliegue AWS Free Tier

## Objetivo

El backend queda preparado para desplegarse con AWS CloudFormation sobre una instancia EC2 de capa gratuita o de bajo costo, ejecutando la imagen Docker del servicio.

La plantilla incluida en:

`infrastructure/cloudformation/backend-ec2.yml`

crea:

- una instancia EC2
- un security group para `22` y `8080`
- un IAM role e instance profile para la instancia
- bootstrap automatico con Docker
- ejecucion del contenedor del backend con variables de entorno

## Variables requeridas

- `BACKEND_IMAGE_URI`: imagen del backend en ECR o Docker Hub
- `MONGODB_URI`: URI de MongoDB Atlas o de tu base en la nube
- `JWT_SECRET`: secreto del token JWT
- `VPC_ID`
- `SUBNET_ID`
- `KEY_PAIR_NAME`

## Variables opcionales

- `AWS_REGION`
- `AWS_SNS_EMAIL_TOPIC_ARN`
- `AWS_SNS_SMS_ENABLED`
- `AWS_SES_EMAIL_ENABLED`
- `MAIL_HOST`
- `MAIL_PORT`
- `MAIL_USERNAME`
- `MAIL_PASSWORD`
- `SPRING_MVC_PATHMATCH_MATCHING_STRATEGY`
- `NOTIFICATION_EMAIL_FROM`
- `BTG_ADMIN_EMAIL`
- `BTG_ADMIN_PASSWORD`
- `BTG_ADMIN_NAME`
- `BTG_ADMIN_PHONE`

## Flujo sugerido

1. Construir la imagen del backend.
2. Publicarla en ECR o Docker Hub.
3. Definir las variables requeridas para CloudFormation.
4. Ejecutar el despliegue con la plantilla `backend-ec2.yml`.
5. Tomar la URL publica entregada en el output `BackendBaseUrl`.

## Admin bootstrap

- Si defines `BTG_ADMIN_EMAIL` y `BTG_ADMIN_PASSWORD`, la aplicacion crea un administrador temporal al iniciar.
- Si ese correo ya existe y todavia no hay otro admin definitivo activo, la aplicacion lo deja en modo bootstrap.
- Antes de crearlo o mantenerlo como bootstrap, valida en MongoDB que no exista ya un administrador definitivo activo distinto.
- Ese usuario temporal solo debe entrar al panel `/admin` para crear el administrador definitivo.
- Cuando el nuevo admin queda creado, el acceso temporal se desactiva automaticamente.
- Si no quieres ese flujo, deja vacias las variables `BTG_ADMIN_*`.

## Nota sobre notificaciones

- Para SMS, el backend usa SNS si la instancia tiene permisos y `AWS_SNS_SMS_ENABLED=true`.
- Para email, puede usar SMTP si defines `MAIL_*`.
- Para demo con SES, activa `AWS_SES_EMAIL_ENABLED=true` y usa un remitente verificado.
- Si la cuenta SES sigue en sandbox, solo funcionaran identidades verificadas como destino.
- Para Swagger con Spring Boot 3.4 y la version incluida de `springdoc`, define `SPRING_MVC_PATHMATCH_MATCHING_STRATEGY=ant_path_matcher`.
