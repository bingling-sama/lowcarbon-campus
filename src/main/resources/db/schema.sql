-- =============================================================
-- 低碳校园资源循环流转系统 数据库初始化脚本 (SQLite)
-- 迭代3：用户、物品、分类、收藏、流转记录、评价完整业务表
-- =============================================================
PRAGMA foreign_keys = ON;

-- 用户表
CREATE TABLE IF NOT EXISTS users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT    NOT NULL UNIQUE,
    password_hash TEXT    NOT NULL,
    salt          TEXT    NOT NULL,
    nickname      TEXT    NOT NULL,
    role          TEXT    NOT NULL DEFAULT 'STUDENT',
    credit_score  REAL    NOT NULL DEFAULT 100.0,
    created_at    TEXT    NOT NULL
);

-- 物品分类表（管理员可维护）
CREATE TABLE IF NOT EXISTS categories (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    name        TEXT NOT NULL UNIQUE,
    description TEXT
);

-- 物品表
CREATE TABLE IF NOT EXISTS items (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    owner_id    INTEGER NOT NULL,
    name        TEXT    NOT NULL,
    category    TEXT    NOT NULL,
    description TEXT,
    price       REAL    NOT NULL,
    status      TEXT    NOT NULL DEFAULT 'AVAILABLE',
    tags        TEXT,
    created_at  TEXT    NOT NULL,
    updated_at  TEXT    NOT NULL,
    FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 收藏表
CREATE TABLE IF NOT EXISTS favorites (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id    INTEGER NOT NULL,
    item_id    INTEGER NOT NULL,
    created_at TEXT    NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE,
    UNIQUE (user_id, item_id)
);

-- 流转记录表
CREATE TABLE IF NOT EXISTS circulation_records (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    item_id    INTEGER NOT NULL,
    seller_id  INTEGER NOT NULL,
    buyer_id   INTEGER NOT NULL,
    status     TEXT    NOT NULL,
    created_at TEXT    NOT NULL,
    FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE,
    FOREIGN KEY (seller_id) REFERENCES users(id),
    FOREIGN KEY (buyer_id) REFERENCES users(id)
);

-- 评价表
CREATE TABLE IF NOT EXISTS evaluations (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    record_id  INTEGER NOT NULL,
    from_user  INTEGER NOT NULL,
    to_user    INTEGER NOT NULL,
    score      INTEGER NOT NULL,
    comment    TEXT,
    created_at TEXT    NOT NULL,
    FOREIGN KEY (record_id) REFERENCES circulation_records(id) ON DELETE CASCADE,
    FOREIGN KEY (from_user) REFERENCES users(id),
    FOREIGN KEY (to_user) REFERENCES users(id)
);

-- 默认分类初始化
INSERT OR IGNORE INTO categories(name, description) VALUES
    ('TEXTBOOK', '教材图书'),
    ('DIGITAL',  '数码配件'),
    ('SPORTS',   '文体用品'),
    ('DAILY',    '生活物资'),
    ('OTHER',    '其他');
