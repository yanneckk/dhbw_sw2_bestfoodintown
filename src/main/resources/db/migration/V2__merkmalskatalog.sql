-- Fixed feature catalogue (agreed with the Basis-App team, chapter 10.1.1)
INSERT INTO merkmal (code, bezeichnung, kategorie) VALUES
    ('SCHARF',      'scharf',       'Geschmack'),
    ('SUESS',       'suess',        'Geschmack'),
    ('ITALIENISCH', 'italienisch',  'Kueche'),
    ('ASIATISCH',   'asiatisch',    'Kueche'),
    ('DEUTSCH',     'deutsch',      'Kueche'),
    ('REGIONAL',    'regional',     'Herkunft'),
    ('BIO',         'bio',          'Herkunft'),
    ('PILZE',       'Pilze',        'Zutat'),
    ('KORIANDER',   'Koriander',    'Zutat'),
    ('KNOBLAUCH',   'Knoblauch',    'Zutat'),
    ('FISCH',       'Fisch',        'Zutat'),
    ('FLEISCH',     'Fleisch',      'Zutat');
