$env:PROJECT_NAME = "tpi-pokemon"
$env:DB_USER     = "postgres"
$env:DB_PASSWORD = "postgres"
$env:DB_NAME     = "pokemon_db"
$env:DB_PORT     = "5432"
$env:PGADMIN_PORT = "5050"

docker compose down
docker compose up -d --wait
Set-Location BE
try {
    .\mvnw spring-boot:run
} finally {
    Set-Location ..
    docker compose down
}
