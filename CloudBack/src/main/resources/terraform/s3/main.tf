terraform {
  required_version = ">= 1.0"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }
}

provider "aws" {
  region = var.aws_region
}

# Crear el Bucket S3
resource "aws_s3_bucket" "website" {
  bucket        = var.bucket_name
  force_destroy = true # Permite borrar el bucket aunque tenga archivos al hacer destroy

  tags = {
    Name      = var.bucket_name
    CreatedBy = var.user_email
    UserName  = var.user_name
    ManagedBy = "CloudLauncher"
  }
}

# Configurar alojamiento estatico (Static Website Hosting)
resource "aws_s3_bucket_website_configuration" "website" {
  bucket = aws_s3_bucket.website.id

  index_document {
    suffix = "index.html"
  }

  error_document {
    key = "error.html"
  }
}

# Desactivar bloqueo de acceso publico (Necesario para sitio web publico)
resource "aws_s3_bucket_public_access_block" "website" {
  bucket = aws_s3_bucket.website.id

  block_public_acls       = true
  block_public_policy     = false
  ignore_public_acls      = true
  restrict_public_buckets = false
}

# Politica del Bucket para permitir lectura publica de objetos
resource "aws_s3_bucket_policy" "website" {
  bucket = aws_s3_bucket.website.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid       = "PublicReadGetObject"
        Effect    = "Allow"
        Principal = "*"
        Action    = "s3:GetObject"
        Resource  = "${aws_s3_bucket.website.arn}/*"
      }
    ]
  })

  # Asegurar que se desactive el bloqueo publico antes de aplicar la politica
  depends_on = [aws_s3_bucket_public_access_block.website]
}

# Sincronizacion del repositorio Git con S3 mediante local-exec en PowerShell para Windows
resource "null_resource" "clone_and_upload" {
  triggers = {
    repo_url = var.github_repo_url
    bucket   = aws_s3_bucket.website.id
  }

  provisioner "local-exec" {
    command = <<EOT
      $TempDir = Join-Path "${path.module}" ".tmp_web_repo"
      if (Test-Path $TempDir) { Remove-Item -Recurse -Force $TempDir }
      New-Item -ItemType Directory -Path $TempDir | Out-Null
      
      Write-Host "Clonando repositorio: $env:REPO_URL..."
      git clone $env:REPO_URL $TempDir
      
      Write-Host "Sincronizando archivos con el bucket S3: $env:BUCKET_NAME..."
      aws s3 sync "$TempDir/" "s3://$env:BUCKET_NAME/" --exclude ".git/*" --exclude ".gitignore" --quiet
      
      Write-Host "Limpiando directorio temporal..."
      Remove-Item -Recurse -Force $TempDir
      Write-Host "¡Sincronización completada con éxito!"
    EOT

    interpreter = ["powershell", "-Command"]

    environment = {
      REPO_URL    = var.github_repo_url
      BUCKET_NAME = aws_s3_bucket.website.id
    }
  }

  depends_on = [
    aws_s3_bucket_website_configuration.website,
    aws_s3_bucket_policy.website
  ]
}
