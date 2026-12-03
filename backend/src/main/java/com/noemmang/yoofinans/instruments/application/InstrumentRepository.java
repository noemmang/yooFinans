package com.noemmang.yoofinans.instruments.application;

import com.noemmang.yoofinans.instruments.domain.Instrument;
import java.util.List;
import java.util.Optional;

// Puerto de lectura del catálogo: lo que los casos de uso necesitan saber de los instrumentos guardados
public interface InstrumentRepository {

    // Devuelve todos los instrumentos del catálogo
    List<Instrument> findAll();

    // Devuelve el instrumento con ese id, o vacío si no existe
    Optional<Instrument> findById(Long id);
}