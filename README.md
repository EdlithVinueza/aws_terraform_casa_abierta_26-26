# Despliegue de Página Web Estática en AWS S3 con Terraform

Este proyecto de Terraform automatiza la creación de un bucket S3 configurado para albergar un sitio web estático, clona un repositorio Git (que contiene los archivos HTML/CSS/JS) y sincroniza los archivos en el bucket de S3, imprimiendo finalmente la URL pública para acceder a la página.

## Requisitos Previos

Antes de ejecutar Terraform, asegúrate de tener instalado y configurado lo siguiente en tu máquina local:

1. **Terraform**: [Instalar Terraform](https://developer.hashicorp.com/terraform/downloads).
2. **Git**: Necesario para clonar el repositorio de la página web.
3. **AWS CLI**: Instalado y configurado con credenciales que tengan permisos para crear buckets de S3 y políticas.
   - Puedes configurarlo ejecutando: `aws configure`

## Uso

1. **Clonar/Copiar estos archivos** en tu directorio de trabajo.
2. **Configurar las variables**:
   - Renombra el archivo `terraform.tfvars.example` a `terraform.tfvars`:
     ```bash
     mv terraform.tfvars.example terraform.tfvars
     ```
   - Abre `terraform.tfvars` y modifica los valores con tus propios datos:
     - `bucket_name`: Debe ser un nombre único global en AWS S3.
     - `github_repo_url`: El enlace `.git` del repositorio que quieres desplegar.
     - `aws_region`: La región de AWS (ej. `us-east-1`).

3. **Inicializar Terraform**:
   ```bash
   terraform init
   ```

4. **Planificar el despliegue** (opcional pero recomendado):
   ```bash
   terraform plan
   ```

5. **Aplicar los cambios**:
   ```bash
   terraform apply
   ```
   *Escribe `yes` cuando se te solicite para confirmar el despliegue.*

6. **Acceder a la página web**:
   - Al finalizar con éxito, Terraform imprimirá en la consola la variable de salida `website_url`.
   - Copia y pega esa URL en tu navegador para ver tu sitio web desplegado.

## Limpieza

Si deseas eliminar todos los recursos creados para evitar cargos adicionales en AWS, ejecuta:
```bash
terraform destroy
```
