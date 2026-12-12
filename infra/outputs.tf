output "acr_name" { value = azurerm_container_registry.acr.name }
output "acr_login_server" { value = azurerm_container_registry.acr.login_server }
output "postgres_fqdn" { value = azurerm_postgresql_flexible_server.pg.fqdn }
output "storage_account" { value = azurerm_storage_account.exports.name }
output "planner_url" {
  value = var.deploy_apps ? "https://${azurerm_container_app.planner[0].ingress[0].fqdn}" : ""
}
