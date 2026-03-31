package edu.pe.cibertec.infracciones.service;

import edu.pe.cibertec.infracciones.exception.PagoYaRealizadoException;
import edu.pe.cibertec.infracciones.model.EstadoMulta;
import edu.pe.cibertec.infracciones.model.Multa;
import edu.pe.cibertec.infracciones.repository.MultaRepository;
import edu.pe.cibertec.infracciones.repository.PagoRepository;
import edu.pe.cibertec.infracciones.service.impl.PagoServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PagoServiceImplTest {

    @Mock private PagoRepository pagoRepository;
    @Mock private MultaRepository multaRepository;

    @InjectMocks
    private PagoServiceImpl servicio;

    private Multa crear(Long id, double monto, EstadoMulta estado, LocalDate emision) {
        Multa m = new Multa();
        m.setId(id);
        m.setMonto(monto);
        m.setEstado(estado);
        m.setFechaEmision(emision);
        m.setFechaVencimiento(emision.plusDays(10));
        return m;
    }

    @Test
    void aplicaDescuento() {
        LocalDate hoy = LocalDate.now();
        Multa m = crear(1L, 500.0, EstadoMulta.PENDIENTE, hoy);

        when(multaRepository.findById(1L)).thenReturn(Optional.of(m));
        when(multaRepository.save(any())).thenReturn(m);
        when(pagoRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var res = servicio.procesarPago(1L);

        assertThat(res.getMontoPagado()).isEqualTo(400.0);
        assertThat(m.getEstado()).isEqualTo(EstadoMulta.PAGADA);
    }

    @Test
    void aplicaRecargo() {
        LocalDate emision = LocalDate.now().minusDays(20);
        Multa m = crear(2L, 200.0, EstadoMulta.VENCIDA, emision);

        when(multaRepository.findById(2L)).thenReturn(Optional.of(m));
        when(multaRepository.save(any())).thenReturn(m);
        when(pagoRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var res = servicio.procesarPago(2L);

        assertThat(res.getMontoPagado()).isEqualTo(230.0);
    }

    @Test
    void errorSiYaPagada() {
        Multa m = crear(3L, 100.0, EstadoMulta.PAGADA, LocalDate.now());

        when(multaRepository.findById(3L)).thenReturn(Optional.of(m));

        assertThatThrownBy(() -> servicio.procesarPago(3L))
                .isInstanceOf(PagoYaRealizadoException.class);
    }
}