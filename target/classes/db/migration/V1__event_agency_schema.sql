CREATE TABLE clients (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    phone VARCHAR(30) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE event_types (
    id SMALLSERIAL PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE event_statuses (
    id SMALLSERIAL PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE events (
    id UUID PRIMARY KEY,
    external_code VARCHAR(30) NOT NULL UNIQUE,
    client_id BIGINT NOT NULL REFERENCES clients(id),
    event_type_id SMALLINT NOT NULL REFERENCES event_types(id),
    event_status_id SMALLINT NOT NULL REFERENCES event_statuses(id),
    title VARCHAR(160) NOT NULL,
    event_date DATE NOT NULL,
    budget NUMERIC(12,2) NOT NULL,
    guest_count INTEGER NOT NULL DEFAULT 0,
    paid BOOLEAN NOT NULL DEFAULT FALSE,
    priority VARCHAR(20) NOT NULL,
    description TEXT,
    archived BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE event_tags (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE event_tag_links (
    event_id UUID NOT NULL REFERENCES events(id) ON DELETE CASCADE,
    tag_id BIGINT NOT NULL REFERENCES event_tags(id) ON DELETE CASCADE,
    PRIMARY KEY (event_id, tag_id)
);

CREATE TABLE event_notes (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL REFERENCES events(id) ON DELETE CASCADE,
    author_id UUID,
    content VARCHAR(2000) NOT NULL,
    pinned BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE user_accounts (
    id UUID PRIMARY KEY,
    email VARCHAR(160) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    temporary_password BOOLEAN NOT NULL DEFAULT TRUE,
    failed_attempts INTEGER NOT NULL DEFAULT 0,
    locked_until TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE roles (
    id SMALLSERIAL PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL
);

CREATE TABLE user_roles (
    user_id UUID NOT NULL REFERENCES user_accounts(id) ON DELETE CASCADE,
    role_id SMALLINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE refresh_sessions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES user_accounts(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE audit_events (
    id UUID PRIMARY KEY,
    user_id UUID REFERENCES user_accounts(id),
    event_type VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id VARCHAR(50),
    correlation_id VARCHAR(64),
    description VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_events_title ON events(title);
CREATE INDEX idx_events_date ON events(event_date);
CREATE INDEX idx_events_budget ON events(budget);
CREATE INDEX idx_events_archived ON events(archived);
CREATE INDEX idx_events_external_code ON events(external_code);
CREATE INDEX idx_audit_created ON audit_events(created_at);

INSERT INTO event_types(code, name) VALUES
('WEDDING','Свадьба'), ('CONFERENCE','Конференция'), ('BIRTHDAY','День рождения'),
('CORPORATE','Корпоратив'), ('OTHER','Другое');
INSERT INTO event_statuses(code, name) VALUES
('PLANNED','Запланировано'), ('CONFIRMED','Подтверждено'),
('COMPLETED','Завершено'), ('CANCELLED','Отменено');
INSERT INTO roles(code, name) VALUES
('ROLE_VIEWER','Просмотр'), ('ROLE_EDITOR','Редактирование'), ('ROLE_ADMIN','Администрирование');

INSERT INTO clients(full_name, email, phone) VALUES
('Анна Смирнова','anna@example.com','+79990000001'),
('Иван Петров','ivan@example.com','+79990000002'),
('Мария Волкова','maria@example.com','+79990000003');

INSERT INTO events(id, external_code, client_id, event_type_id, event_status_id, title, event_date, budget, guest_count, paid, priority, description)
VALUES
('11111111-1111-1111-1111-111111111111','EV-2026-001',1,1,2,'Свадьба Анны','2026-06-12',250000,80,true,'HIGH','Полное оформление площадки'),
('22222222-2222-2222-2222-222222222222','EV-2026-002',2,2,1,'IT-конференция','2026-07-03',480000,300,false,'CRITICAL','Сцена и техническое сопровождение'),
('33333333-3333-3333-3333-333333333333','EV-2026-003',3,3,3,'День рождения','2026-02-14',90000,30,true,'MEDIUM','Вечеринка на 30 гостей');
