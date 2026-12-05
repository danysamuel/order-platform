CREATE TABLE products (
                          id          BIGSERIAL PRIMARY KEY,
                          name        VARCHAR(150)   NOT NULL,
                          description TEXT,
                          price       NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
                          stock       INTEGER        NOT NULL DEFAULT 0 CHECK (stock >= 0),
                          created_at  TIMESTAMP      NOT NULL DEFAULT now(),
                          updated_at  TIMESTAMP      NOT NULL DEFAULT now()
);