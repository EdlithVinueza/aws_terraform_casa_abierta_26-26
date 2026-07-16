output "bucket_name" {
  description = "Nombre del bucket S3 creado"
  value       = aws_s3_bucket.website.id
}

output "website_url" {
  description = "Endpoint publico del sitio web estatico en S3"
  value       = "http://${aws_s3_bucket_website_configuration.website.website_endpoint}"
}
