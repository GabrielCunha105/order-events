variable "project_name" { default = "order-events-tf" }
variable "postgres_image" { default = "postgres:19.0-trixie" }
variable "postgres_user" { default = "orders" }
variable "postgres_password" {
  default   = "example"
  sensitive = true
}
variable "postgres_db" { default = "orders" }
variable "postgres_port" { default = 5432 }
