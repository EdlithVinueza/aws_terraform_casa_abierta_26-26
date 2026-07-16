variable "bucket_name" {
  description = "Nombre unico global para el Bucket S3"
  type        = string
}

variable "user_email" {
  description = "Email del usuario que crea el bucket"
  type        = string
}

variable "aws_region" {
  description = "Region de AWS a desplegar"
  type        = string
  default     = "us-east-1"
}

variable "user_name" {
  description = "Nombre del usuario que crea el bucket"
  type        = string
}

variable "github_repo_url" {
  description = "La URL del repositorio de Git que contiene la página web estática"
  type        = string
}
