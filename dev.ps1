docker compose down
docker compose up -d --wait
Set-Location BE
try {
    mvn spring-boot:run
} finally {
    Set-Location ..
    docker compose down
}
