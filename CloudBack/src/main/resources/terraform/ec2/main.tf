terraform {
  required_version = ">= 1.8.0"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
  }
}

provider "aws" {
  region = var.aws_region
}

# Obtener la AMI más reciente de Amazon Linux 2023
data "aws_ssm_parameter" "al2023_ami" {
  name = "/aws/service/ami-amazon-linux-latest/al2023-ami-kernel-default-x86_64"
}

# Obtener la VPC por defecto
data "aws_vpc" "default" {
  default = true
}

# Obtener las subnets de la VPC por defecto
data "aws_subnets" "default" {
  filter {
    name   = "vpc-id"
    values = [data.aws_vpc.default.id]
  }
}

# Grupo de Seguridad para permitir HTTP (puerto 80) y SSH (puerto 22)
resource "aws_security_group" "web_sg" {
  name        = "${var.deployment_name}-sg"
  description = "Creado por CloudLauncher - Permite trafico HTTP y SSH"
  vpc_id      = data.aws_vpc.default.id

  ingress {
    description = "HTTP desde cualquier parte"
    from_port   = 80
    to_port     = 80
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  ingress {
    description = "SSH desde cualquier parte"
    from_port   = 22
    to_port     = 22
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = {
    Name      = "${var.deployment_name}-sg"
    ManagedBy = "CloudLauncher"
  }
}

# Instancia EC2
resource "aws_instance" "web" {
  ami                    = data.aws_ssm_parameter.al2023_ami.value
  instance_type          = var.instance_type
  vpc_security_group_ids = [aws_security_group.web_sg.id]
  subnet_id              = element(data.aws_subnets.default.ids, 0)
  
  associate_public_ip_address = true

  user_data = templatefile("${path.module}/user_data.sh.tftpl", {
    repo_url = var.github_repo_url
  })

  user_data_replace_on_change = true

  tags = {
    Name      = "deploy-by-${var.user_name}"
    CreatedBy = var.user_email
    UserName  = var.user_name
    CreatedAt = timestamp()
    ManagedBy = "CloudLauncher"
  }

  lifecycle {
    ignore_changes = [tags["CreatedAt"]]
  }
}
