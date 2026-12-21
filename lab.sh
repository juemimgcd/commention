[ -r ./.env ] || { echo "缺少练习环境配置 .env" >&2; return 1; }
set -a
. ./.env
COMPOSE_FILE=compose.yaml:compose.rabbitmq.yaml
HMDP_DB_PORT=23306
HMDP_DB_NAME=hmdp_lab
HMDP_DB_USER=lab
HMDP_DB_PASSWORD=$LAB_DB
HMDP_REDIS_PORT=26379
HMDP_REDIS_PASSWORD=$LAB_REDIS
SERVER_PORT=18081
set +a
base=http://127.0.0.1:18081
db() {
  docker compose exec -T db sh -c \
    'export MYSQL_PWD="$MYSQL_PASSWORD"; exec mysql -ulab -N -B --default-character-set=utf8mb4 hmdp_lab "$@"' sh "$@"
}
rds() { docker compose exec -T redis redis-cli -n 13 --raw "$@"; }
data() { jq -er 'if .success then .data else error(.errorMsg) end'; }
run_lab() { "${LAB_MVN:-mvn}" -q compile spring-boot:run; }
