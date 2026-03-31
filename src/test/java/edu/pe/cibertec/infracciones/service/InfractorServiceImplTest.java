package edu.pe.cibertec.infracciones.service;

import edu.pe.cibertec.infracciones.exception.InfractorNotFoundException;
import edu.pe.cibertec.infracciones.model.EstadoMulta;
import edu.pe.cibertec.infracciones.model.Infractor;
import edu.pe.cibertec.infracciones.model.Multa;
import edu.pe.cibertec.infracciones.repository.InfractorRepository;
import edu.pe.cibertec.infracciones.repository.MultaRepository;
import edu.pe.cibertec.infracciones.repository.VehiculoRepository;
import edu.pe.cibertec.infracciones.service.impl.InfractorServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class InfractorServiceImplTest {

    @Mock private InfractorRepository infractorRepository;
    @Mock private VehiculoRepository vehiculoRepository;
    @Mock private MultaRepository multaRepository;

    @InjectMocks
    private InfractorServiceImpl servicio;


    private Infractor crearInfractor(Long id, boolean bloqueado) {
        Infractor i = new Infractor();
        i.setId(id);
        i.setNombre("Carlos");
        i.setApellido("Quispe");
        i.setDni("12345678");
        i.setEmail("carlos@notiene.com");
        i.setBloqueado(bloqueado);
        return i;
    }

    private Multa multaVencida() {
        Multa m = new Multa();
        m.setEstado(EstadoMulta.VENCIDA);
        return m;
    }

    @Nested
    @DisplayName("verificarBloqueo — casos de bloqueo")
    class VerificarBloqueoTests {

        @Test
        @DisplayName("Debe bloquear infractor con exactamente 3 multas vencidas")
        void bloqueaCon3Multas() {

            Long idInfractor = 1L;
            Infractor infractor = crearInfractor(idInfractor, false);

            when(infractorRepository.findById(idInfractor))
                    .thenReturn(Optional.of(infractor));
            when(multaRepository.findByInfractor_IdAndEstado(idInfractor, EstadoMulta.VENCIDA))
                    .thenReturn(List.of(multaVencida(), multaVencida(), multaVencida()));


            servicio.verificarBloqueo(idInfractor);


            ArgumentCaptor<Infractor> captor = ArgumentCaptor.forClass(Infractor.class);
            verify(infractorRepository).save(captor.capture());
            assertThat(captor.getValue().isBloqueado()).isTrue();
        }

        @Test
        @DisplayName("Debe bloquear infractor con más de 3 multas vencidas")
        void conCincoMultasVencidas_debeActivarBloqueo() {
            Long idInfractor = 2L;
            Infractor infractor = crearInfractor(idInfractor, false);

            when(infractorRepository.findById(idInfractor)).thenReturn(Optional.of(infractor));
            when(multaRepository.findByInfractor_IdAndEstado(idInfractor, EstadoMulta.VENCIDA))
                    .thenReturn(List.of(
                            multaVencida(), multaVencida(), multaVencida(),
                            multaVencida(), multaVencida()
                    ));

            servicio.verificarBloqueo(idInfractor);

            ArgumentCaptor<Infractor> captor = ArgumentCaptor.forClass(Infractor.class);
            verify(infractorRepository).save(captor.capture());
            assertThat(captor.getValue().isBloqueado()).isTrue();
        }

        @Test
        @DisplayName("No debe bloquear con solo 2 multas vencidas")
        void conDosMultasVencidas_noBloqueaYNoGuarda() {
            Long idInfractor = 3L;
            Infractor infractor = crearInfractor(idInfractor, false);

            when(infractorRepository.findById(idInfractor)).thenReturn(Optional.of(infractor));
            when(multaRepository.findByInfractor_IdAndEstado(idInfractor, EstadoMulta.VENCIDA))
                    .thenReturn(List.of(multaVencida(), multaVencida()));

            servicio.verificarBloqueo(idInfractor);


            verify(infractorRepository, never()).save(any());
            assertThat(infractor.isBloqueado()).isFalse();
        }

        @Test
        @DisplayName("No debe llamar a save si el infractor ya está bloqueado (idempotencia)")
        void noGuardaSiYaEstaBloqueado() {
            Long idInfractor = 4L;

            Infractor infractor = crearInfractor(idInfractor, true);

            when(infractorRepository.findById(idInfractor)).thenReturn(Optional.of(infractor));
            when(multaRepository.findByInfractor_IdAndEstado(idInfractor, EstadoMulta.VENCIDA))
                    .thenReturn(List.of(multaVencida(), multaVencida(), multaVencida()));

            servicio.verificarBloqueo(idInfractor);


            verify(multaRepository).findByInfractor_IdAndEstado(idInfractor, EstadoMulta.VENCIDA);
            verify(infractorRepository, never()).save(any());
        }

        @Test
        @DisplayName("Multas PAGADAS no cuentan para el bloqueo")
        void multasPagadasNoInfluyenEnConteo() {
            Long idInfractor = 5L;
            Infractor infractor = crearInfractor(idInfractor, false);

            when(infractorRepository.findById(idInfractor)).thenReturn(Optional.of(infractor));

            when(multaRepository.findByInfractor_IdAndEstado(idInfractor, EstadoMulta.VENCIDA))
                    .thenReturn(List.of());

            servicio.verificarBloqueo(idInfractor);

            verify(infractorRepository, never()).save(any());
            assertThat(infractor.isBloqueado()).isFalse();
        }


    }
}
