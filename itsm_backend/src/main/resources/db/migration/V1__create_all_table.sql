CREATE TABLE users
(
    id          BIGSERIAL PRIMARY KEY,
    keycloak_id VARCHAR(50)  NOT NULL UNIQUE,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    full_name   VARCHAR(100) NOT NULL,
    email       VARCHAR(100) NOT NULL UNIQUE,
    role        VARCHAR(20)  NOT NULL,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE products
(
    id                BIGSERIAL PRIMARY KEY,
    name              VARCHAR(35)        NOT NULL,
    serial_number     VARCHAR(50) UNIQUE NOT NULL,
    purchase_date     TIMESTAMP          NOT NULL,
    warranty_end_date TIMESTAMP          NOT NULL,
    product_type      VARCHAR(35)        NOT NULL,
    status            VARCHAR(35)        NOT NULL,
    created_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP,

    owner_id          BIGINT,

    CONSTRAINT fk_product_owner FOREIGN KEY (owner_id) REFERENCES users (id)
);

CREATE TABLE tickets
(
    id              BIGSERIAL PRIMARY KEY,
    title           VARCHAR(150) NOT NULL,
    description     VARCHAR(255) NOT NULL,
    priority        VARCHAR(20)  NOT NULL,
    status          VARCHAR(30)  NOT NULL,
    sla_target_date TIMESTAMP    NOT NULL,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    created_by      BIGINT       NOT NULL,
    assigned_to     BIGINT,
    product_id      BIGINT,

    CONSTRAINT fk_ticket_creator FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_ticket_assignee FOREIGN KEY (assigned_to) REFERENCES users (id),
    CONSTRAINT fk_ticket_product FOREIGN KEY (product_id) REFERENCES products (id)
);

CREATE TABLE comments
(
    id         BIGSERIAL PRIMARY KEY,
    content    VARCHAR(1000) NOT NULL,
    type       VARCHAR(20)   NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    user_id    BIGINT        NOT NULL,
    ticket_id  BIGINT        NOT NULL,

    CONSTRAINT fk_comment_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_comment_ticket FOREIGN KEY (ticket_id) REFERENCES tickets (id)
);

CREATE TABLE worklogs
(
    id         BIGSERIAL PRIMARY KEY,
    time_spent BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    agent_id    BIGINT NOT NULL,
    ticket_id  BIGINT NOT NULL,

    CONSTRAINT fk_worklog_user FOREIGN KEY (agent_id) REFERENCES users (id),
    CONSTRAINT fk_worklog_ticket FOREIGN KEY (ticket_id) REFERENCES tickets (id)
);

CREATE TABLE attachments
(
    id         BIGSERIAL PRIMARY KEY,
    file_path  VARCHAR(255) NOT NULL,
    file_type  VARCHAR(50)  NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    ticket_id  BIGINT       NOT NULL,

    CONSTRAINT fk_attachment_ticket FOREIGN KEY (ticket_id) REFERENCES tickets (id)
);