#!/usr/bin/env bash
# Deploy to Azure: platform (Terraform), images to ACR, container apps (Terraform), seed, plan.
source "$(dirname "${BASH_SOURCE[0]}")/cloud-lib.sh"
az_check
TAG="${IMAGE_TAG:-v1}"
echo "== $(date -u +%FT%TZ) deploy start (subscription from az account show)"

echo "== 1. terraform apply: group, network, ACR, Postgres, storage, Container Apps environment"
tf init -input=false >/dev/null
# on a re-run the apps already exist: keep them (deploy_apps=false would delete them)
APPS=false; tf state list 2>/dev/null | grep -q '^azurerm_container_app\.' && APPS=true
tf apply -auto-approve -var "subscription_id=$SUB" -var "deploy_apps=$APPS" -var "image_tag=$TAG"

echo "== 2. images to ACR"
ACR="$(out acr_name)"; LOGIN="$(out acr_login_server)"
az acr login --subscription "$SUB" -n "$ACR" >/dev/null
docker compose build engine planner
for img in engine planner; do
  docker tag "jcmp/$img:local" "$LOGIN/jcmp/$img:$TAG"
  docker push -q "$LOGIN/jcmp/$img:$TAG"
done
az acr repository list --subscription "$SUB" -n "$ACR" -o tsv

echo "== 3. terraform apply: container apps (Flyway migrates the database when the planner starts)"
tf apply -auto-approve -var "subscription_id=$SUB" -var deploy_apps=true -var "image_tag=$TAG"
URL="$(out planner_url)"
echo "BASE_URL=$URL" > .local/cloud.env
wait_http "$URL/actuator/health" 240

echo "== 4. seed targets and the 12 requests"
bash scripts/seed.sh "$URL"
echo "== $(date -u +%FT%TZ) deploy done: $URL"
