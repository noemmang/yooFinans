-- Horas límite de las fichas de Vanguard (hora de Irlanda)
update instruments set order_cutoff = '11:00' where isin = 'IE00B03HCZ61' and instrument_type = 'FUND';
update instruments set order_cutoff = '14:00' where isin = 'IE0032126645' and instrument_type = 'FUND';
