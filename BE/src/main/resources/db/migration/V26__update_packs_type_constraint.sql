ALTER TABLE packs
    DROP CONSTRAINT IF EXISTS packs_pack_type_check;

ALTER TABLE packs
    ADD CONSTRAINT packs_pack_type_check
        CHECK (pack_type IN ('WELCOME', 'LEVEL_UP', 'FREE', 'BASIC', 'ADVANCED'));
