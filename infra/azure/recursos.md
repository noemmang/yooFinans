# Recursos de Azure de YooFinans

Creados con `az` CLI. Sin secretos: los valores sensibles viven como secretos del Job.

| Recurso | Nombre | Notas |
|---|---|---|
| Grupo de recursos | `rg-yoofinans` | Región `germanywestcentral` |
| Entorno de Container Apps | `cae-yoofinans` | Plan Consumption; crea solo su espacio de logs |
| Job de ingestión | `job-yoofinans-ingestion` | Cron `30 18 * * 1-5` (UTC), mismo código que el backend con el perfil `ingestion` |
| Identidad de despliegue | `github-yoofinans` | Registro de aplicación con credencial federada de GitHub, rol Contributor solo sobre el grupo |
| Imagen | `ghcr.io/noemmang/yoofinans-backend` | Pública, sin secretos |