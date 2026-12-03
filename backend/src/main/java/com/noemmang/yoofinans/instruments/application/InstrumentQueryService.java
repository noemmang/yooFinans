package com.noemmang.yoofinans.instruments.application;

import com.noemmang.yoofinans.instruments.domain.Instrument;
import com.noemmang.yoofinans.instruments.domain.InstrumentNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Caso de uso de consulta del catálogo: lista instrumentos y busca uno por id
@Service
@Transactional(readOnly = true)
public class InstrumentQueryService {

    private final InstrumentRepository instrumentRepository;

    public InstrumentQueryService(InstrumentRepository instrumentRepository) {
        this.instrumentRepository = instrumentRepository;
    }

    // Devuelve todos los instrumentos del catálogo
    public List<Instrument> listInstruments() {
        return instrumentRepository.findAll();
    }

    // Devuelve el instrumento con ese id o lanza InstrumentNotFoundException si no existe
    public Instrument getInstrument(Long id) {
        return instrumentRepository.findById(id).orElseThrow(() -> new InstrumentNotFoundException(id));
    }
}