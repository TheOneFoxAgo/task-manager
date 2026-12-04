CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Команды
CREATE TABLE team (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500)
);

-- 2. Участники команд
CREATE TABLE team_member (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    team_id UUID NOT NULL REFERENCES team(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    password_hash TEXT,
    admin_login TEXT,
    CONSTRAINT uq_team_member_name UNIQUE (team_id, name)
);

CREATE INDEX idx_team_member_team_id ON team_member(team_id);

-- 3. Задачи
CREATE TABLE task (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    team_id UUID NOT NULL REFERENCES team(id) ON DELETE CASCADE,
    creator_id UUID NOT NULL REFERENCES team_member(id) ON DELETE CASCADE,
    executor_id UUID REFERENCES team_member(id) ON DELETE SET NULL,
    title VARCHAR(100) NOT NULL,
    description VARCHAR(2000),
    is_open BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_task_team_updated ON task(team_id, updated_at);
CREATE INDEX idx_task_executor_completed ON task(executor_id, is_open);

-- 4. Получатели задачи
CREATE TABLE task_recipient (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_id UUID NOT NULL REFERENCES task(id) ON DELETE CASCADE,
    team_id UUID NOT NULL REFERENCES team(id) ON DELETE CASCADE,
    member_id UUID NOT NULL REFERENCES team_member(id) ON DELETE CASCADE,
    CONSTRAINT uq_task_recipient UNIQUE (task_id, member_id)
);

CREATE INDEX idx_task_recipient_task_id ON task_recipient(task_id);
CREATE INDEX idx_task_recipient_member_id ON task_recipient(member_id);

-- 5. Приглашения
CREATE TABLE invite (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    member_id UUID NOT NULL REFERENCES team_member(id) ON DELETE CASCADE,
    token_hash TEXT NOT NULL UNIQUE
);

CREATE INDEX idx_invite_member_id ON invite(member_id);

-- 6. Уведомления
CREATE TABLE notification (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    member_id UUID NOT NULL REFERENCES team_member(id) ON DELETE CASCADE,
    team_id UUID NOT NULL REFERENCES team(id) ON DELETE CASCADE,
    task_id UUID REFERENCES task(id) ON DELETE SET NULL,
    actor_id UUID REFERENCES team_member(id) ON DELETE SET NULL,
    task_title VARCHAR(100) NOT NULL,
    type TEXT NOT NULL CHECK (
        type IN ('task_created', 'task_taken', 'task_completed', 'task_declined', 'task_deleted')
    ),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notification_member_created ON notification(member_id, created_at DESC);
