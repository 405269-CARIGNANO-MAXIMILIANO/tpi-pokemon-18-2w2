-- 1. Permitir NULL en receiver_id (el aceptante se llena al completar el trade)
ALTER TABLE trades ALTER COLUMN receiver_id DROP NOT NULL;

-- 2. Reemplazar el CHECK constraint con los nuevos estados del flujo abierto
ALTER TABLE trades DROP CONSTRAINT IF EXISTS trades_status_check;
ALTER TABLE trades ADD CONSTRAINT trades_status_check
    CHECK (status IN ('OPEN', 'COMPLETED', 'INCOMPLETE', 'CANCELLED'));

-- 3. Cambiar el DEFAULT de status a OPEN
ALTER TABLE trades ALTER COLUMN status SET DEFAULT 'OPEN';

-- 4. Migrar registros existentes al nuevo esquema de estados
UPDATE trades SET status = 'CANCELLED' WHERE status IN ('PENDING', 'REJECTED');
UPDATE trades SET status = 'COMPLETED' WHERE status = 'ACCEPTED';
