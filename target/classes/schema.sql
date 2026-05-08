-- ============================================================
-- schema.sql  –  Order Booking & Portfolio API
-- ============================================================

-- Traders
CREATE TABLE IF NOT EXISTS traders (
    id          VARCHAR(50)  PRIMARY KEY,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Portfolio positions per trader / stock
CREATE TABLE IF NOT EXISTS portfolio_positions (
    id          BIGSERIAL    PRIMARY KEY,
    trader_id   VARCHAR(50)  NOT NULL REFERENCES traders(id),
    stock       VARCHAR(20)  NOT NULL,
    sector      VARCHAR(50)  NOT NULL,
    quantity    INT          NOT NULL DEFAULT 0,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_trader_stock       UNIQUE (trader_id, stock),
    CONSTRAINT chk_quantity_non_neg  CHECK  (quantity >= 0)
);

-- Orders
CREATE TABLE IF NOT EXISTS orders (
    id          BIGSERIAL    PRIMARY KEY,
    trader_id   VARCHAR(50)  NOT NULL REFERENCES traders(id),
    stock       VARCHAR(20)  NOT NULL,
    sector      VARCHAR(50)  NOT NULL,
    quantity    INT          NOT NULL,
    side        VARCHAR(4)   NOT NULL,
    status      VARCHAR(10)  NOT NULL DEFAULT 'PENDING',
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_side     CHECK (side   IN ('BUY',  'SELL')),
    CONSTRAINT chk_status   CHECK (status IN ('PENDING', 'FILLED', 'CANCELLED')),
    CONSTRAINT chk_qty_pos  CHECK (quantity > 0)
);

-- Indexes for common query patterns
CREATE INDEX IF NOT EXISTS idx_orders_trader_status ON orders (trader_id, status);
CREATE INDEX IF NOT EXISTS idx_positions_trader     ON portfolio_positions (trader_id);
