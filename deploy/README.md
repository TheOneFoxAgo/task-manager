# Развёртывание Self-hosted Task Manager

## Архитектура

```mermaid
flowchart TD
    client[Android] -->|HTTPS 443| nginx[Nginx]
    nginx -->|HTTP 8000| api[FastAPI]
    api -->|SQL 5432| db[(PostgreSQL)]
    api -->|Чтение| config[config.json]
    migrate[Миграции] -->|SQL| db
```

Все серверные компоненты запускаются через Docker Compose.
Наружу публикуется только HTTPS-порт Nginx. PostgreSQL находится
во внутренней сети, а данные сохраняются в томе postgres-data.
API запускается после успешного применения миграций.

## 1. Подготовка окружения

Необходимы Docker Engine, Docker Compose и OpenSSL.
Команды выполняются из корня репозитория.

```bash
cp .env.example .env
mkdir -p deploy/local/admins deploy/local/tls
chmod 700 deploy/local
chmod 755 deploy/local/admins
chmod 600 .env
openssl rand -hex 32
```

Сгенерированный пароль необходимо указать в POSTGRES_PASSWORD
в файле .env.

Файл .env, конфигурация администраторов и TLS-ключи не должны
попадать в репозиторий.

## 2. Настройка администратора

Соберите образ backend и сгенерируйте Argon2id-хэш пароля:

```bash
docker compose build backend

docker compose run --rm --no-deps backend python -c 'from getpass import getpass; from hashlib import sha256; from argon2 import PasswordHasher; p = getpass(); assert 8 <= len(p) <= 64; print(PasswordHasher().hash(sha256(p.encode()).hexdigest()))'
```

Создайте файл deploy/local/admins/config.json:

```json
{
  "admins": [
    {
      "login": "admin",
      "password_hash": "<Argon2id hash>"
    }
  ]
}
```

```bash
chmod 644 deploy/local/admins/config.json
```

Конфигурация монтируется в контейнер в режиме read-only.
Изменение списка администраторов не требует перезапуска API.

## 3. Настройка HTTPS

Для рабочего сервера необходимо использовать сертификат доверенного
удостоверяющего центра. Разместите файлы:

- deploy/local/tls/fullchain.pem
- deploy/local/tls/privkey.pem

Для локального тестирования можно создать самоподписанный сертификат:

```bash
openssl req -x509 -newkey rsa:2048 -nodes -days 7 \
  -subj '/CN=localhost' \
  -addext 'subjectAltName=DNS:localhost,IP:127.0.0.1' \
  -keyout deploy/local/tls/privkey.pem \
  -out deploy/local/tls/fullchain.pem
```

Для локального теста установите в .env:

```dotenv
HTTPS_BIND_ADDRESS=127.0.0.1
HTTPS_PORT=8443
```

Самоподписанный сертификат предназначен только для тестирования.

## 4. Запуск сервера

```bash
docker compose up -d --build
docker compose ps -a
docker compose logs migrate
```

Ожидаемое состояние:

- db — healthy;
- migrate — exited (0);
- backend — healthy;
- nginx — running.

Для проверки API при локальном развёртывании:

```bash
curl --cacert deploy/local/tls/fullchain.pem \
  -i -H 'Content-Type: application/json' \
  --data '{}' \
  https://127.0.0.1:8443/api/v1/auth/admin/login
```

Ожидается HTTP 400, поскольку обязательные поля запроса отсутствуют.

Базовый адрес API для Android-клиента:

https://<host>/api/v1

## 5. Миграции

Миграции размещаются в backend/migrations и применяются автоматически.
Каждая миграция имеет уникальный номер в формате NNN_description.sql.

История и контрольные суммы сохраняются в schema_migrations.
Повторное применение исключено. При ошибке изменения откатываются.

Уже применённые миграции изменять нельзя. Для изменения схемы
необходимо создавать новую SQL-миграцию.

## 6. Обновление и остановка

Перед обновлением рекомендуется создать резервную копию базы данных.

```bash
docker compose stop nginx backend
docker compose up -d --build
```

При остановке сервера данные сохраняются:

```bash
docker compose down
```

Не используйте docker compose down -v, если необходимо сохранить БД.

## 7. Ресурсы и безопасность

- PostgreSQL и API не публикуют свои порты наружу.
- Конфигурация администратора и TLS-ключи подключаются read-only.
- Backend работает без root-прав с read-only файловой системой.
- Установлены лимиты памяти и ротация журналов.

Суммарный лимит памяти контейнеров составляет 1,75 ГиБ.
Соответствие количественным требованиям производительности
необходимо дополнительно проверять на целевом сервере под нагрузкой.

## 8. Автоматизированная проверка

Запуск из корня репозитория:

```bash
sh deploy/smoke-test.sh
```

Smoke-тест разворачивает отдельный Compose-проект, проверяет HTTPS,
аутентификацию, обновление конфигурации администраторов, миграции,
создание команды и сохранение данных после пересоздания PostgreSQL.

После завершения тестовые контейнеры, сети и тома удаляются автоматически.
По умолчанию используется порт 18443.
