
-- ==========================================
-- DO AN: PHAN MEM CHAT ONLINE
-- DATABASE: chat_online
-- ==========================================

-- 1. TAO CO SO DU LIEU
CREATE DATABASE IF NOT EXISTS chat_online
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

-- 2. SU DUNG DATABASE
USE chat_online;

-- ==========================================
-- 3. BANG USERS: QUAN LY NGUOI DUNG
-- ==========================================

CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE,
    phone VARCHAR(15),
    avatar VARCHAR(500),
    status ENUM('online', 'offline') DEFAULT 'offline',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ==========================================
-- 4. BANG CONVERSATIONS: CUOC TRO CHUYEN
-- ==========================================

CREATE TABLE IF NOT EXISTS conversations (
    conversation_id INT AUTO_INCREMENT PRIMARY KEY,
    conversation_name VARCHAR(100),
    type ENUM('private', 'group') NOT NULL DEFAULT 'private',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ==========================================
-- 5. BANG CONVERSATION_MEMBERS:
-- QUAN LY THANH VIEN CUOC TRO CHUYEN
-- ==========================================

CREATE TABLE IF NOT EXISTS conversation_members (
    conversation_id INT NOT NULL,
    user_id INT NOT NULL,
    joined_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (conversation_id, user_id),

    CONSTRAINT fk_members_conversation
        FOREIGN KEY (conversation_id)
        REFERENCES conversations(conversation_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,

    CONSTRAINT fk_members_user
        FOREIGN KEY (user_id)
        REFERENCES users(user_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ==========================================
-- 6. BANG MESSAGES: QUAN LY TIN NHAN
-- ==========================================

CREATE TABLE IF NOT EXISTS messages (
    message_id INT AUTO_INCREMENT PRIMARY KEY,
    conversation_id INT NOT NULL,
    sender_id INT NOT NULL,
    content TEXT,
    message_type ENUM('text', 'image', 'video', 'file')
        NOT NULL DEFAULT 'text',
    sent_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    is_read TINYINT(1) DEFAULT 0,

    CONSTRAINT fk_messages_conversation
        FOREIGN KEY (conversation_id)
        REFERENCES conversations(conversation_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,

    CONSTRAINT fk_messages_sender
        FOREIGN KEY (sender_id)
        REFERENCES users(user_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,

    INDEX idx_messages_conversation_time
        (conversation_id, sent_at)
) ENGINE=InnoDB;

-- ==========================================
-- 7. BANG ATTACHMENTS: FILE DINH KEM
-- ==========================================

CREATE TABLE IF NOT EXISTS attachments (
    attachment_id INT AUTO_INCREMENT PRIMARY KEY,
    message_id INT NOT NULL,
    file_url VARCHAR(500) NOT NULL,
    file_type ENUM('image', 'video', 'file') NOT NULL,
    file_size BIGINT DEFAULT 0,
    uploaded_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_attachments_message
        FOREIGN KEY (message_id)
        REFERENCES messages(message_id)
        ON DELETE CASCADE
        ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ==========================================
-- 8. KIEM TRA CAC BANG DA TAO
-- ==========================================

SHOW TABLES;

-- ==========================================
-- 9. KIEM TRA CAU TRUC CAC BANG
-- ==========================================

DESCRIBE users;
DESCRIBE conversations;
DESCRIBE conversation_members;
DESCRIBE messages;
DESCRIBE attachments;
