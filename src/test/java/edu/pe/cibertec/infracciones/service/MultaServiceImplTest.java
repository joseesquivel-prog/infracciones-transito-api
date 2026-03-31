package edu.pe.cibertec.infracciones.service;

import edu.pe.cibertec.infracciones.model.EstadoMulta;
import edu.pe.cibertec.infracciones.model.Multa;
import edu.pe.cibertec.infracciones.repository.MultaRepository;
import edu.pe.cibertec.infracciones.service.impl.MultaServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MultaServiceImplTest {

    @Mock private MultaRepository multaRepository;

    @InjectMocks
    private MultaServiceImpl servicio;

    private Multa crear(LocalDate fecha) {
        Multa m = new Multa();
        m.setEstado(EstadoMulta.PENDIENTE);
        m.setFechaVencimiento(fecha);
        return m;
    }

    @Test
    void cambiaAVencidaSiYaPaso() {
        Multa m = crear(LocalDate.now().minusDays(1));

        when(multaRepository.findByEstado(EstadoMulta.PENDIENTE))
                .thenReturn(List.of(m));

        servicio.actualizarEstados();

        assertThat(m.getEstado()).isEqualTo(EstadoMulta.VENCIDA);
        verify(multaRepository).saveAll(anyList());
    }

    @Test
    void noCambiaSiNoVence() {
        Multa m = crear(LocalDate.now().plusDays(5));

        when(multaRepository.findByEstado(EstadoMulta.PENDIENTE))
                .thenReturn(List.of(m));

        servicio.actualizarEstados();

        assertThat(m.getEstado()).isEqualTo(EstadoMulta.PENDIENTE);
        verify(multaRepository, never()).saveAll(anyList());
    }
}