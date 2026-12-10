variable "jwt_secret" {
  type      = string
  sensitive = true
}

locals {
  registry  = split("/", aws_ecr_repository.services["user-service"].repository_url)[0]
  db_base   = "jdbc:postgresql://${aws_db_instance.postgres.address}:5432/userdb"
  db_secret = aws_db_instance.postgres.master_user_secret[0].secret_arn

  services = {
    "api-gateway" = {
      port = 8080
      db   = false
      env = {
        USER_SERVICE_URL    = "http://user-service:8081"
        PRODUCT_SERVICE_URL = "http://product-service:8082"
        ORDER_SERVICE_URL   = "http://order-service:8083"
      }
    }
    "user-service" = {
      port = 8081
      db   = true
      env  = {}
    }
    "product-service" = {
      port = 8082
      db   = true
      env  = {}
    }
    "order-service" = {
      port = 8083
      db   = true
      env = {
        PRODUCT_SERVICE_URL = "http://product-service:8082"
      }
    }
  }
}

resource "aws_service_discovery_http_namespace" "main" {
  name = "order-platform"
}

resource "aws_ecs_task_definition" "svc" {
  for_each                 = local.services
  family                   = each.key
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = 256
  memory                   = 512
  execution_role_arn       = aws_iam_role.task_execution.arn

  container_definitions = jsonencode([{
    name         = each.key
    image        = "${local.registry}/order-platform/${each.key}:latest"
    essential    = true
    portMappings = [{ name = each.key, containerPort = each.value.port }]

    environment = concat(
      [{ name = "JWT_SECRET", value = var.jwt_secret }],
      [for k, v in each.value.env : { name = k, value = v }],
      each.value.db ? [
        { name = "SPRING_DATASOURCE_URL", value = "${local.db_base}?currentSchema=${replace(each.key, "-", "_")}" },
        { name = "SPRING_DATASOURCE_USERNAME", value = "app" },
        { name = "SPRING_FLYWAY_SCHEMAS", value = replace(each.key, "-", "_") }
      ] : []
    )

    secrets = each.value.db ? [
      { name = "SPRING_DATASOURCE_PASSWORD", valueFrom = "${local.db_secret}:password::" }
    ] : []

    logConfiguration = {
      logDriver = "awslogs"
      options = {
        awslogs-group         = aws_cloudwatch_log_group.app.name
        awslogs-region        = "ap-southeast-2"
        awslogs-stream-prefix = each.key
      }
    }
  }])
}

resource "aws_ecs_service" "svc" {
  for_each        = local.services
  name            = each.key
  cluster         = aws_ecs_cluster.main.id
  task_definition = aws_ecs_task_definition.svc[each.key].arn
  desired_count   = 1
  launch_type     = "FARGATE"

  network_configuration {
    subnets          = aws_subnet.public[*].id
    security_groups  = [aws_security_group.ecs.id]
    assign_public_ip = true
  }

  service_connect_configuration {
    enabled   = true
    namespace = aws_service_discovery_http_namespace.main.arn
    service {
      port_name = each.key
      client_alias {
        port     = each.value.port
        dns_name = each.key
      }
    }
  }

  dynamic "load_balancer" {
    for_each = each.key == "api-gateway" ? [1] : []
    content {
      target_group_arn = aws_lb_target_group.gateway.arn
      container_name   = each.key
      container_port   = 8080
    }
  }
}