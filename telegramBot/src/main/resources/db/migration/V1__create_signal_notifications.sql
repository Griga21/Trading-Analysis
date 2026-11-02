CREATE TABLE signal_notifications (
    id BIGSERIAL PRIMARY KEY,
    ticker VARCHAR(20) NOT NULL,
    candle_timestamp TIMESTAMPTZ NOT NULL,
    horizon INTEGER NOT NULL CHECK (horizon > 0),
    threshold NUMERIC(5, 4) NOT NULL CHECK (threshold >= 0.5 AND threshold <= 1),
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'SENT', 'FAILED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    sent_at TIMESTAMPTZ,
    CONSTRAINT uq_signal_notification
        UNIQUE (ticker, candle_timestamp, horizon, threshold)
);
