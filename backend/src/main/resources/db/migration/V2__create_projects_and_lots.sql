CREATE TABLE projects (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    location VARCHAR(160) NOT NULL,
    description TEXT NOT NULL,
    status VARCHAR(40) NOT NULL,
    starting_price NUMERIC(14, 2) NOT NULL,
    area_range VARCHAR(80) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_projects_status CHECK (status IN ('PLANNED', 'ACTIVE', 'SOLD_OUT'))
);

CREATE TABLE lots (
    id BIGSERIAL PRIMARY KEY,
    project_id BIGINT NOT NULL,
    code VARCHAR(40) NOT NULL,
    area_square_meters NUMERIC(12, 2) NOT NULL,
    price NUMERIC(14, 2) NOT NULL,
    status VARCHAR(40) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_lots_project FOREIGN KEY (project_id) REFERENCES projects (id),
    CONSTRAINT uq_lots_project_code UNIQUE (project_id, code),
    CONSTRAINT chk_lots_status CHECK (status IN ('AVAILABLE', 'RESERVED', 'SOLD'))
);

CREATE INDEX idx_lots_project_id ON lots (project_id);
CREATE INDEX idx_lots_status ON lots (status);

INSERT INTO projects (name, location, description, status, starting_price, area_range)
VALUES
    (
        'Reserva Terrum Quimbaya',
        'Quimbaya, Quindio',
        'Proyecto campestre con lotes amplios, enfoque familiar y cercania a vias principales del Quindio.',
        'ACTIVE',
        95000000.00,
        '1.200 m2 - 2.500 m2'
    ),
    (
        'Mirador del Valle',
        'Montenegro, Quindio',
        'Parcelacion planeada para segunda vivienda, con vista al paisaje cafetero y zonas comunes proyectadas.',
        'PLANNED',
        120000000.00,
        '1.500 m2 - 3.000 m2'
    );

INSERT INTO lots (project_id, code, area_square_meters, price, status)
VALUES
    (1, 'A-01', 1250.00, 95000000.00, 'AVAILABLE'),
    (1, 'A-02', 1320.00, 99000000.00, 'RESERVED'),
    (1, 'B-07', 2100.00, 158000000.00, 'AVAILABLE'),
    (2, 'M-01', 1800.00, 120000000.00, 'AVAILABLE'),
    (2, 'M-02', 2400.00, 164000000.00, 'AVAILABLE');
