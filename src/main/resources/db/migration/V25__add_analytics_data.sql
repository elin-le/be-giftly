ALTER TABLE product_variant ADD COLUMN cost_price NUMERIC(19, 2);
ALTER TABLE order_item ADD COLUMN unit_cost_snapshot NUMERIC(19, 2);
ALTER TABLE order_item_component ADD COLUMN unit_cost_snapshot NUMERIC(19, 2);
ALTER TABLE "order" ADD COLUMN visitor_id UUID;

CREATE TABLE product_view_event (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL REFERENCES product(id) ON DELETE CASCADE,
    visitor_id UUID NOT NULL,
    viewed_on DATE NOT NULL DEFAULT CURRENT_DATE,
    viewed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_product_view_visitor_day UNIQUE (product_id, visitor_id, viewed_on)
);

CREATE INDEX idx_product_view_event_product_date ON product_view_event(product_id, viewed_on);
CREATE INDEX idx_order_visitor_id ON "order"(visitor_id);