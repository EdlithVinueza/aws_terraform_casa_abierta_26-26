variable "aws_region" {
  description = "La región de AWS donde se crearán los recursos."
  type        = string
  default     = "us-east-1"
}

variable "bucket_name" {
  description = "El nombre del bucket de S3. Debe ser único globalmente."
  type        = string
}

variable "github_repo_url" {
  description = "La URL del repositorio de Git que contiene la página web estática (ej: https://github.com/usuario/mi-pagina-web.git)"
  type        = string
}

variable "index_document" {
  description = "El nombre del documento de inicio de la página web."
  type        = string
  default     = "index.html"
}

variable "error_document" {
  description = "El nombre del documento de error de la página web (opcional)."
  type        = string
  default     = "error.html"
}
