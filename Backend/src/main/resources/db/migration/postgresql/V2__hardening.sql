UPDATE users SET email = LOWER(email) WHERE email IS NOT NULL;
UPDATE contacts SET user_email = LOWER(user_email) WHERE user_email IS NOT NULL;
UPDATE contacts SET friend_email = LOWER(friend_email) WHERE friend_email IS NOT NULL;
UPDATE messages SET sender = LOWER(sender) WHERE sender IS NOT NULL;
UPDATE messages SET receiver = LOWER(receiver) WHERE receiver IS NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uk_users_email ON users (email);
CREATE UNIQUE INDEX IF NOT EXISTS uk_contacts_pair ON contacts (user_email, friend_email);
CREATE INDEX IF NOT EXISTS idx_contacts_user_status ON contacts (user_email, status);
CREATE INDEX IF NOT EXISTS idx_messages_pair_time ON messages (sender, receiver, timestamp);
CREATE INDEX IF NOT EXISTS idx_messages_receiver_time ON messages (receiver, sender, timestamp);
