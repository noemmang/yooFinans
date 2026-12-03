package com.noemmang.yoofinans.instruments.adapter.out;

import com.noemmang.yoofinans.instruments.application.InstrumentRepository;
import com.noemmang.yoofinans.instruments.domain.Instrument;
import org.springframework.data.jpa.repository.JpaRepository;

// Adaptador de persistencia: Spring Data genera la implementación del puerto InstrumentRepository
public interface SpringDataInstrumentRepository extends JpaRepository<Instrument, Long>, InstrumentRepository {
}