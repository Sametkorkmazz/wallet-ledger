#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

export JWT_SECRET="${JWT_SECRET:-$(openssl rand -base64 32)}"
docker compose up -d --wait postgres

trap 'kill 0' EXIT
(cd backend/walletledger && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local) &
(cd frontend && npm run dev)