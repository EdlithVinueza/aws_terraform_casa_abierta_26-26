output "instance_id" {
  description = "ID de la instancia EC2 creada"
  value       = aws_instance.web.id
}

output "public_ip" {
  description = "Direccion IP publica de la instancia"
  value       = aws_instance.web.public_ip
}

output "website_url" {
  description = "URL publica para acceder a la aplicacion"
  value       = "http://${aws_instance.web.public_ip}"
}
