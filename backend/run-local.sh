#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
if [ -z "${JWT_SECRET:-}" ]; then
  JWT_SECRET="$(openssl rand -base64 48 | tr -d '\n')"
  export JWT_SECRET
fi
exec ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
