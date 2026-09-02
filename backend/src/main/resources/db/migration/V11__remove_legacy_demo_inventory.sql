DELETE FROM project_documents
WHERE project_id IN (
    SELECT p.id
    FROM projects p
    WHERE (
        p.name = 'Reserva Terrum Quimbaya'
        AND p.slug = 'project-1'
        AND p.location = 'Quimbaya, Quindio'
        AND p.description = 'Proyecto campestre con lotes amplios, enfoque familiar y cercania a vias principales del Quindio.'
        AND p.status = 'ACTIVE'
        AND p.starting_price = 95000000.00
        AND p.area_range = '1.200 m2 - 2.500 m2'
    ) OR (
        p.name = 'Mirador del Valle'
        AND p.slug = 'project-2'
        AND p.location = 'Montenegro, Quindio'
        AND p.description = 'Parcelacion planeada para segunda vivienda, con vista al paisaje cafetero y zonas comunes proyectadas.'
        AND p.status = 'PLANNED'
        AND p.starting_price = 120000000.00
        AND p.area_range = '1.500 m2 - 3.000 m2'
    )
)
AND NOT EXISTS (
    SELECT 1
    FROM leads lead_direct
    WHERE lead_direct.project_id = project_documents.project_id
)
AND NOT EXISTS (
    SELECT 1
    FROM leads lead_lot
    JOIN lots project_lot ON project_lot.id = lead_lot.lot_id
    WHERE project_lot.project_id = project_documents.project_id
);

DELETE FROM lots
WHERE id IN (
    SELECT l.id
    FROM lots l
    JOIN projects p ON p.id = l.project_id
    WHERE (
        p.name = 'Reserva Terrum Quimbaya'
        AND p.slug = 'project-1'
        AND p.location = 'Quimbaya, Quindio'
        AND p.description = 'Proyecto campestre con lotes amplios, enfoque familiar y cercania a vias principales del Quindio.'
        AND p.status = 'ACTIVE'
        AND p.starting_price = 95000000.00
        AND p.area_range = '1.200 m2 - 2.500 m2'
        AND (
            (l.code = 'A-01' AND l.area_square_meters = 1250.00 AND l.price = 95000000.00 AND l.status = 'AVAILABLE')
            OR (l.code = 'A-02' AND l.area_square_meters = 1320.00 AND l.price = 99000000.00 AND l.status = 'RESERVED')
            OR (l.code = 'B-07' AND l.area_square_meters = 2100.00 AND l.price = 158000000.00 AND l.status = 'AVAILABLE')
        )
    ) OR (
        p.name = 'Mirador del Valle'
        AND p.slug = 'project-2'
        AND p.location = 'Montenegro, Quindio'
        AND p.description = 'Parcelacion planeada para segunda vivienda, con vista al paisaje cafetero y zonas comunes proyectadas.'
        AND p.status = 'PLANNED'
        AND p.starting_price = 120000000.00
        AND p.area_range = '1.500 m2 - 3.000 m2'
        AND (
            (l.code = 'M-01' AND l.area_square_meters = 1800.00 AND l.price = 120000000.00 AND l.status = 'AVAILABLE')
            OR (l.code = 'M-02' AND l.area_square_meters = 2400.00 AND l.price = 164000000.00 AND l.status = 'AVAILABLE')
        )
    )
)
AND NOT EXISTS (
    SELECT 1
    FROM leads lead_direct
    WHERE lead_direct.project_id = lots.project_id
)
AND NOT EXISTS (
    SELECT 1
    FROM leads lead_lot
    WHERE lead_lot.lot_id = lots.id
);

DELETE FROM projects
WHERE id IN (
    SELECT p.id
    FROM projects p
    WHERE (
        p.name = 'Reserva Terrum Quimbaya'
        AND p.slug = 'project-1'
        AND p.location = 'Quimbaya, Quindio'
        AND p.description = 'Proyecto campestre con lotes amplios, enfoque familiar y cercania a vias principales del Quindio.'
        AND p.status = 'ACTIVE'
        AND p.starting_price = 95000000.00
        AND p.area_range = '1.200 m2 - 2.500 m2'
    ) OR (
        p.name = 'Mirador del Valle'
        AND p.slug = 'project-2'
        AND p.location = 'Montenegro, Quindio'
        AND p.description = 'Parcelacion planeada para segunda vivienda, con vista al paisaje cafetero y zonas comunes proyectadas.'
        AND p.status = 'PLANNED'
        AND p.starting_price = 120000000.00
        AND p.area_range = '1.500 m2 - 3.000 m2'
    )
)
AND NOT EXISTS (
    SELECT 1
    FROM leads lead_direct
    WHERE lead_direct.project_id = projects.id
)
AND NOT EXISTS (
    SELECT 1
    FROM leads lead_lot
    JOIN lots project_lot ON project_lot.id = lead_lot.lot_id
    WHERE project_lot.project_id = projects.id
)
AND NOT EXISTS (
    SELECT 1
    FROM lots remaining_lot
    WHERE remaining_lot.project_id = projects.id
);
