variable "github_repo_url" {
  description = "URL del repositorio publico de GitHub a clonar"
  type        = string
}

variable "deployment_name" {
  description = "Nombre identificativo unico del despliegue"
  type        = string
}

variable "user_email" {
  description = "Email del usuario que crea la instancia"
  type        = string
}

variable "aws_region" {
  description = "Region de AWS a desplegar"
  type        = string
  default     = "us-east-1"
}

variable "instance_type" {
  description = "Tipo de instancia EC2"
  type        = string
  default     = "t2.micro"
}

variable "user_name" {
  description = "Nombre del usuario que crea la instancia"
  type        = string
}
