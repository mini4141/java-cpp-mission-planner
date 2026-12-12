# Container apps (second apply, after the images are in ACR). The engine is internal; the planner is the
# public entry and serves the map page. Apps reach each other by name inside the environment.
locals {
  acr = azurerm_container_registry.acr.login_server
}

resource "azurerm_container_app" "engine" {
  count                        = var.deploy_apps ? 1 : 0
  name                         = "engine"
  resource_group_name          = azurerm_resource_group.rg.name
  container_app_environment_id = azurerm_container_app_environment.env.id
  revision_mode                = "Single"
  workload_profile_name        = "Consumption"
  tags                         = local.tags
  depends_on                   = [azurerm_role_assignment.acr_pull]

  identity {
    type         = "UserAssigned"
    identity_ids = [azurerm_user_assigned_identity.apps.id]
  }
  registry {
    server   = local.acr
    identity = azurerm_user_assigned_identity.apps.id
  }
  ingress {
    external_enabled           = false
    target_port                = 50051
    transport                  = "http2"
    allow_insecure_connections = true
    traffic_weight {
      latest_revision = true
      percentage      = 100
    }
  }
  template {
    min_replicas = 1
    max_replicas = 1
    container {
      name   = "engine"
      image  = "${local.acr}/jcmp/engine:${var.image_tag}"
      cpu    = 0.5
      memory = "1Gi"
    }
  }
}

resource "azurerm_container_app" "planner" {
  count                        = var.deploy_apps ? 1 : 0
  name                         = "planner"
  resource_group_name          = azurerm_resource_group.rg.name
  container_app_environment_id = azurerm_container_app_environment.env.id
  revision_mode                = "Single"
  workload_profile_name        = "Consumption"
  tags                         = local.tags
  depends_on                   = [azurerm_role_assignment.acr_pull, azurerm_postgresql_flexible_server_database.app]

  identity {
    type         = "UserAssigned"
    identity_ids = [azurerm_user_assigned_identity.apps.id]
  }
  registry {
    server   = local.acr
    identity = azurerm_user_assigned_identity.apps.id
  }
  secret {
    name  = "db-password"
    value = random_password.postgres.result
  }
  secret {
    name  = "storage-connection"
    value = azurerm_storage_account.exports.primary_connection_string
  }
  ingress {
    external_enabled = true
    target_port      = 8080
    transport        = "auto"
    traffic_weight {
      latest_revision = true
      percentage      = 100
    }
  }
  template {
    min_replicas = 1
    max_replicas = 1
    container {
      name   = "planner"
      image  = "${local.acr}/jcmp/planner:${var.image_tag}"
      cpu    = 0.5
      memory = "1Gi"
      env {
        name  = "DB_URL"
        value = "jdbc:postgresql://${azurerm_postgresql_flexible_server.pg.fqdn}:5432/planner?sslmode=require"
      }
      env {
        name  = "DB_USER"
        value = "planner"
      }
      env {
        name        = "DB_PASSWORD"
        secret_name = "db-password"
      }
      env {
        name  = "ENGINE_ADDR"
        value = "engine:80"
      }
      env {
        name  = "EXPORT_BACKEND"
        value = "azure"
      }
      env {
        name        = "AZURE_STORAGE_CONNECTION_STRING"
        secret_name = "storage-connection"
      }
      startup_probe {
        transport               = "HTTP"
        port                    = 8080
        path                    = "/actuator/health"
        failure_count_threshold = 30
        interval_seconds        = 5
      }
    }
  }
}
