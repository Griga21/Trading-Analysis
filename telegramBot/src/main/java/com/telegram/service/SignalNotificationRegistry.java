package com.telegram.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.telegram.controllers.SignalNotificationRequest;

import lombok.RequiredArgsConstructor;

/**
 * Stores delivery attempts durably so retries of the same analytical signal do
 * not result in duplicate Telegram messages after a bot restart.
 */
@Service
@RequiredArgsConstructor
public class SignalNotificationRegistry {

    private final JdbcTemplate jdbcTemplate;

    public boolean claim(SignalNotificationRequest signal) {
        int inserted = jdbcTemplate.update("""
                INSERT INTO signal_notifications
                    (ticker, candle_timestamp, horizon, threshold, status)
                VALUES (?, CAST(? AS TIMESTAMPTZ), ?, ?, 'PENDING')
                ON CONFLICT (ticker, candle_timestamp, horizon, threshold) DO NOTHING
                """,
                signal.ticker().toUpperCase(), signal.asOf(), signal.horizon(), signal.threshold());
        return inserted == 1;
    }

    public void markSent(SignalNotificationRequest signal) {
        updateStatus(signal, "SENT", true);
    }

    public void markFailed(SignalNotificationRequest signal) {
        updateStatus(signal, "FAILED", false);
    }

    private void updateStatus(SignalNotificationRequest signal, String status, boolean markSentAt) {
        jdbcTemplate.update("""
                UPDATE signal_notifications
                SET status = ?, sent_at = CASE WHEN ? THEN now() ELSE sent_at END
                WHERE ticker = ?
                  AND candle_timestamp = CAST(? AS TIMESTAMPTZ)
                  AND horizon = ?
                  AND threshold = ?
                """,
                status, markSentAt, signal.ticker().toUpperCase(), signal.asOf(),
                signal.horizon(), signal.threshold());
    }
}
