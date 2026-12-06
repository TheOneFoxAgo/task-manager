# Бэкенд Task Manager

## Локальный запуск входа администратора

В папке `backend` установите зависимости.

```powershell
python -m pip install -r requirements.txt
```

Сгенерируйте Argon2id-хэш от SHA-256 пароля. Команда запрашивает пароль без отображения в терминале.

```powershell
python -c "from getpass import getpass; from hashlib import sha256; from argon2 import PasswordHasher; p = getpass(); assert 8 <= len(p) <= 64; print(PasswordHasher().hash(sha256(p.encode('utf-8')).hexdigest()))"
```

Создайте локальный JSON-файл вне репозитория и подставьте в него полученный хэш.

```json
{
  "admins": [
    {"login": "admin", "password_hash": "<Argon2id hash>"}
  ]
}
```

Укажите путь к этому файлу и запустите приложение.

```powershell
$env:TASK_MANAGER_ADMIN_CONFIG = 'C:\path\to\admin-config.json'
python -m uvicorn main:app --host 127.0.0.1 --port 8000
```

`POST /api/v1/auth/admin/login` принимает JSON с полями `login` и `password`. Успешный запрос возвращает `200` без тела, невалидный запрос — `400`, неверные учётные данные — `401`. Конфигурация перечитывается при каждом запросе. Для развёртывания используйте HTTPS через reverse proxy.

## Создание команды

Для запуска укажите строку подключения PostgreSQL в `DATABASE_URL` и примените SQL-миграции из папки `migrations` по порядку. Для базы с уже применённой начальной схемой достаточно `002_team_description_limit.sql`.

`POST /api/v1/teams` требует заголовок Basic с логином администратора и hex SHA-256 пароля. Обязательные поля JSON — `name`, `members` и `creatorName`. Имя создателя должно входить в список участников. При успехе сервер возвращает `201` с созданной командой.

## Приглашение участника

Администратор команды отправляет `POST /api/v1/teams/{teamId}/members/{memberId}/invite` с Basic Auth. Сервер возвращает `201` и поле `token`. В базе хранится SHA-256 токена.

Для установки пароля отправьте `POST /api/v1/auth/invite/{inviteToken}` с JSON-полем `password` длиной 8–64 символа. При успехе ответ содержит `teamName` и `memberName`. Повторная установка уже заданного пароля возвращает `400`. Незнакомый токен или удалённый участник дают `404`.
