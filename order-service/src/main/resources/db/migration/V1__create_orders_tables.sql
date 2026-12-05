CREATE TABLE orders (
                        id            BIGSERIAL PRIMARY KEY,
                        user_email    VARCHAR(255)   NOT NULL,
                        status        VARCHAR(20)    NOT NULL,
                        total_amount  NUMERIC(12, 2) NOT NULL,
                        created_at    TIMESTAMP      NOT NULL DEFAULT now()
);

CREATE TABLE order_items (
                             id            BIGSERIAL PRIMARY KEY,
                             order_id      BIGINT         NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
                             product_id    BIGINT         NOT NULL,
                             product_name  VARCHAR(150)   NOT NULL,
                             unit_price    NUMERIC(10, 2) NOT NULL,
                             quantity      INTEGER        NOT NULL CHECK (quantity > 0),
                             line_total    NUMERIC(12, 2) NOT NULL
);

CREATE INDEX idx_orders_user_email ON orders(user_email);
CREATE INDEX idx_order_items_order_id ON order_items(order_id);