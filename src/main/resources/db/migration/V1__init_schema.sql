-- =====================================================================
-- Expense Tracker - initial schema (MySQL 8)
-- users 1 ──< categories
-- users 1 ──< expenses >── 1 categories
-- users 1 ──< incomes  >── 1 categories
-- =====================================================================

CREATE TABLE users (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    full_name   VARCHAR(100) NOT NULL,
    email       VARCHAR(150) NOT NULL,
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt hash, never plain text',
    role        VARCHAR(20)  NOT NULL DEFAULT 'USER',
    enabled     BIT(1)       NOT NULL DEFAULT 1,
    created_at  DATETIME(6)  NOT NULL,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE categories (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(50)  NOT NULL,
    type        VARCHAR(20)  NOT NULL COMMENT 'EXPENSE or INCOME',
    color       VARCHAR(7)   NOT NULL COMMENT 'Hex colour used in charts',
    icon        VARCHAR(50)  NOT NULL COMMENT 'Bootstrap icon name',
    is_default  BIT(1)       NOT NULL DEFAULT 0,
    user_id     BIGINT       NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    CONSTRAINT pk_categories PRIMARY KEY (id),
    CONSTRAINT uk_categories_user_type_name UNIQUE (user_id, type, name),
    CONSTRAINT fk_categories_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_categories_type CHECK (type IN ('EXPENSE', 'INCOME'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE expenses (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    title           VARCHAR(100)   NOT NULL,
    amount          DECIMAL(12, 2) NOT NULL,
    description     VARCHAR(500)   NULL,
    expense_date    DATE           NOT NULL,
    payment_method  VARCHAR(30)    NOT NULL,
    category_id     BIGINT         NOT NULL,
    user_id         BIGINT         NOT NULL,
    created_at      DATETIME(6)    NOT NULL,
    updated_at      DATETIME(6)    NOT NULL,
    CONSTRAINT pk_expenses PRIMARY KEY (id),
    CONSTRAINT fk_expenses_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    -- RESTRICT: a category that is still in use cannot be deleted
    CONSTRAINT fk_expenses_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT,
    CONSTRAINT ck_expenses_amount CHECK (amount > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Every query is scoped by user_id first, so it leads each composite index
CREATE INDEX idx_expenses_user_date     ON expenses (user_id, expense_date);
CREATE INDEX idx_expenses_user_category ON expenses (user_id, category_id);
CREATE INDEX idx_expenses_user_payment  ON expenses (user_id, payment_method);

CREATE TABLE incomes (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    source          VARCHAR(100)   NOT NULL,
    amount          DECIMAL(12, 2) NOT NULL,
    description     VARCHAR(500)   NULL,
    income_date     DATE           NOT NULL,
    category_id     BIGINT         NOT NULL,
    user_id         BIGINT         NOT NULL,
    created_at      DATETIME(6)    NOT NULL,
    updated_at      DATETIME(6)    NOT NULL,
    CONSTRAINT pk_incomes PRIMARY KEY (id),
    CONSTRAINT fk_incomes_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_incomes_category FOREIGN KEY (category_id) REFERENCES categories (id) ON DELETE RESTRICT,
    CONSTRAINT ck_incomes_amount CHECK (amount > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX idx_incomes_user_date     ON incomes (user_id, income_date);
CREATE INDEX idx_incomes_user_category ON incomes (user_id, category_id);
