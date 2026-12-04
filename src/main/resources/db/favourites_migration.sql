-- Phase C Migration: Add favourites table for EV Station Finder & Slot Booking
-- Review and execute manually against the MySQL `ev_station` database before testing Favourites endpoints.

CREATE TABLE IF NOT EXISTS favourites (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    station_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_favourites_user_station UNIQUE (user_id, station_id),
    CONSTRAINT fk_favourites_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_favourites_station FOREIGN KEY (station_id) REFERENCES charging_stations (id) ON DELETE CASCADE
);
