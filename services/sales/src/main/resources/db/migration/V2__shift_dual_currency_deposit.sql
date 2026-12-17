ALTER TABLE shifts
    ADD COLUMN IF NOT EXISTS opening_cash_usd NUMERIC(19, 2) NOT NULL DEFAULT 0.00;

ALTER TABLE shifts
    ADD COLUMN IF NOT EXISTS opening_cash_khr NUMERIC(19, 2) NOT NULL DEFAULT 0.00;

UPDATE shifts
SET opening_cash_usd = opening_cash
WHERE opening_cash_usd = 0.00 AND opening_cash > 0.00 AND currency = 'USD';

UPDATE shifts
SET opening_cash_khr = opening_cash
WHERE opening_cash_khr = 0.00 AND opening_cash > 0.00 AND currency = 'KHR';
