output "postgres_container_name" {
  value = docker_container.postgres.name
}

output "postgres_port" {
  value = var.postgres_port
}

output "postgres_jdbc_url" {
  value = "jdbc:postgresql://localhost:${var.postgres_port}/${var.postgres_db}"
}
