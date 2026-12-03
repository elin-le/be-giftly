ALTER TABLE gift_box_config ADD COLUMN purchased_at TIMESTAMP;

CREATE INDEX idx_gift_box_config_active_user
    ON gift_box_config (user_id)
    WHERE purchased_at IS NULL;