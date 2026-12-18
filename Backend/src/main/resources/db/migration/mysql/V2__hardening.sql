UPDATE users SET email = LOWER(email) WHERE email IS NOT NULL;
UPDATE contacts SET user_email = LOWER(user_email) WHERE user_email IS NOT NULL;
UPDATE contacts SET friend_email = LOWER(friend_email) WHERE friend_email IS NOT NULL;
UPDATE messages SET sender = LOWER(sender) WHERE sender IS NOT NULL;
UPDATE messages SET receiver = LOWER(receiver) WHERE receiver IS NOT NULL;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'users' AND index_name = 'uk_users_email') = 0, 'CREATE UNIQUE INDEX uk_users_email ON users (email)', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'contacts' AND index_name = 'uk_contacts_pair') = 0, 'CREATE UNIQUE INDEX uk_contacts_pair ON contacts (user_email, friend_email)', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'contacts' AND index_name = 'idx_contacts_user_status') = 0, 'CREATE INDEX idx_contacts_user_status ON contacts (user_email, status)', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'messages' AND index_name = 'idx_messages_pair_time') = 0, 'CREATE INDEX idx_messages_pair_time ON messages (sender, receiver, timestamp)', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'messages' AND index_name = 'idx_messages_receiver_time') = 0, 'CREATE INDEX idx_messages_receiver_time ON messages (receiver, sender, timestamp)', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
