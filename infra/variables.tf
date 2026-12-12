variable "subscription_id" {
  type = string
}

variable "location" {
  type    = string
  default = "southeastasia"
}

# First apply creates the platform (registry, network, database, storage); the second, after
# scripts/deploy.sh pushed the images, adds the container apps.
variable "deploy_apps" {
  type    = bool
  default = false
}

variable "image_tag" {
  type    = string
  default = "v1"
}
