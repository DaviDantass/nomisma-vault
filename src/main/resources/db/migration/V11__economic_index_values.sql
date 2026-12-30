CREATE TABLE economic_index_values
(
    series_code    VARCHAR(10)    NOT NULL,
    reference_date DATE           NOT NULL,
    percent        DECIMAL(20, 8) NOT NULL,

    PRIMARY KEY (series_code, reference_date)
);
