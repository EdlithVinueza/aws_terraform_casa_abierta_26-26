resource "aws_s3_bucket" "website" {
  bucket        = var.bucket_name
  force_destroy = true # Permite eliminar el bucket incluso si tiene objetos al destruir la infraestructura
}

# Configurar el bloqueo de acceso público para permitir políticas públicas
resource "aws_s3_bucket_public_access_block" "website" {
  bucket = aws_s3_bucket.website.id

  block_public_acls       = true
  block_public_policy     = false
  ignore_public_acls      = true
  restrict_public_buckets = false
}

# Configuración de S3 como sitio web estático
resource "aws_s3_bucket_website_configuration" "website" {
  bucket = aws_s3_bucket.website.id

  index_document {
    suffix = var.index_document
  }

  error_document {
    key = var.error_document
  }
}

# Política de bucket para permitir la lectura pública de los objetos
resource "aws_s3_bucket_policy" "public_read" {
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

  # Aseguramos que la política se aplique después de desactivar el bloqueo de políticas públicas
  depends_on = [
    aws_s3_bucket_public_access_block.website
  ]
}

# Recurso para clonar el repositorio Git y subir los archivos a S3 usando AWS CLI
resource "null_resource" "clone_and_upload" {
  triggers = {
    repo_url = var.github_repo_url
    bucket   = aws_s3_bucket.website.id
  }

  provisioner "local-exec" {
    command = <<EOT
      TEMP_DIR="${path.module}/.tmp_web_repo"
      
      # Limpiar cualquier residuo previo
      rm -rf $TEMP_DIR
      mkdir -p $TEMP_DIR

      echo "Clonando repositorio: $REPO_URL..."
      git clone $REPO_URL $TEMP_DIR

      echo "Sincronizando archivos con el bucket S3: $BUCKET_NAME..."
      aws s3 sync $TEMP_DIR/ s3://$BUCKET_NAME/ --exclude ".git/*" --exclude ".gitignore"

      echo "Limpiando directorio temporal..."
      rm -rf $TEMP_DIR
      echo "¡Sincronización completada con éxito!"
    EOT

    environment = {
      REPO_URL    = var.github_repo_url
      BUCKET_NAME = aws_s3_bucket.website.id
    }
  }

  depends_on = [
    aws_s3_bucket_website_configuration.website,
    aws_s3_bucket_policy.public_read
  ]
}
