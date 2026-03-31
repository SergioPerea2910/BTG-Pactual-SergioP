#!/bin/bash
set -euo pipefail

STACK_NAME="${STACK_NAME:-btg-fondos-backend}"
TEMPLATE_FILE="${TEMPLATE_FILE:-infrastructure/cloudformation/backend-ec2.yml}"

: "${VPC_ID:?Define VPC_ID}"
: "${SUBNET_ID:?Define SUBNET_ID}"
: "${KEY_PAIR_NAME:?Define KEY_PAIR_NAME}"
: "${BACKEND_IMAGE_URI:?Define BACKEND_IMAGE_URI}"
: "${MONGODB_URI:?Define MONGODB_URI}"
: "${JWT_SECRET:?Define JWT_SECRET}"

aws cloudformation deploy \
  --template-file "$TEMPLATE_FILE" \
  --stack-name "$STACK_NAME" \
  --capabilities CAPABILITY_NAMED_IAM \
  --parameter-overrides \
    VpcId="$VPC_ID" \
    SubnetId="$SUBNET_ID" \
    KeyPairName="$KEY_PAIR_NAME" \
    BackendImageUri="$BACKEND_IMAGE_URI" \
    MongoDbUri="$MONGODB_URI" \
    JwtSecret="$JWT_SECRET" \
    AllowedCidr="${ALLOWED_CIDR:-0.0.0.0/0}" \
    AwsRegion="${AWS_REGION:-us-east-1}" \
    CorsAllowedOrigins="${APP_CORS_ALLOWED_ORIGINS:-http://localhost:4200,http://localhost}" \
    AwsSesEmailEnabled="${AWS_SES_EMAIL_ENABLED:-false}" \
    SnsEmailTopicArn="${AWS_SNS_EMAIL_TOPIC_ARN:-}" \
    SnsSmsEnabled="${AWS_SNS_SMS_ENABLED:-false}" \
    MailHost="${MAIL_HOST:-}" \
    MailPort="${MAIL_PORT:-587}" \
    MailUsername="${MAIL_USERNAME:-}" \
    MailPassword="${MAIL_PASSWORD:-}" \
    NotificationEmailFrom="${NOTIFICATION_EMAIL_FROM:-no-reply@btg-pactual.local}" \
    BootstrapAdminEmail="${BTG_ADMIN_EMAIL:-}" \
    BootstrapAdminPassword="${BTG_ADMIN_PASSWORD:-}" \
    BootstrapAdminName="${BTG_ADMIN_NAME:-Administrador BTG}" \
    BootstrapAdminPhone="${BTG_ADMIN_PHONE:-+570000000000}"
