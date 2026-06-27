ALTER TABLE player_collection
    DROP CONSTRAINT player_collection_quantity_check;

ALTER TABLE player_collection
    ADD CONSTRAINT player_collection_quantity_check CHECK (quantity >= 1);
