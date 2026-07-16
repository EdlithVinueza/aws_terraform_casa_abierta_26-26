output "website_url" {
  description = "La URL pública para acceder a la página web estática."
  value       = "http://${aws_s3_bucket_website_configuration.website.website_endpoint}"
}

output "bucket_name" {
  description = "El nombre del bucket S3 creado."
  value       = aws_s3_bucket.website.id
}
