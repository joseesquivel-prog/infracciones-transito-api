package edu.pe.cibertec.infracciones.service.impl;

import edu.pe.cibertec.infracciones.dto.PagoResponseDTO;
import edu.pe.cibertec.infracciones.exception.MultaNotFoundException;
import edu.pe.cibertec.infracciones.exception.PagoYaRealizadoException;
import edu.pe.cibertec.infracciones.model.EstadoMulta;
import edu.pe.cibertec.infracciones.model.Multa;
import edu.pe.cibertec.infracciones.model.Pago;
import edu.pe.cibertec.infracciones.repository.MultaRepository;
import edu.pe.cibertec.infracciones.repository.PagoRepository;
import edu.pe.cibertec.infracciones.service.IPagoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PagoServiceImpl implements IPagoService {

    private static final int D_P_P = 5;
    private static final double PR_DES = 0.20;
    private static final double PR_REC    = 0.15;

    private final PagoRepository pagoRepository;
    private final MultaRepository multaRepository;


    @Override
    public PagoResponseDTO procesarPago(Long multaId) {
        Multa multa = multaRepository.findById(multaId)
                .orElseThrow(() -> new MultaNotFoundException(multaId));

        if (multa.getEstado() == EstadoMulta.PAGADA)
            throw new PagoYaRealizadoException(multaId);

        LocalDate hoy = LocalDate.now();
        AjusteEconomico ajuste = calcularAjuste(multa, hoy);

        Pago pago = registrarPago(multa, ajuste, hoy);


        multa.setEstado(EstadoMulta.PAGADA);
        multaRepository.save(multa);

        return mapToResponse(pago);
    }

    @Override
    public List<PagoResponseDTO> obtenerPagosPorInfractor(Long infractorId) {
        return pagoRepository.findByMulta_Infractor_Id(infractorId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }


    private AjusteEconomico calcularAjuste(Multa multa, LocalDate fechaPago) {
        double montoBase = multa.getMonto();
        long diasDesdeEmision = ChronoUnit.DAYS.between(multa.getFechaEmision(), fechaPago);

        double descuento = (diasDesdeEmision <= D_P_P)
                ? montoBase * PR_DES
                : 0.0;

        double recargo = fechaPago.isAfter(multa.getFechaVencimiento())
                ? montoBase * PR_REC
                : 0.0;

        double montoPagado = montoBase - descuento + recargo;
        return new AjusteEconomico(descuento, recargo, montoPagado);
    }

    private Pago registrarPago(Multa multa, AjusteEconomico ajuste, LocalDate fecha) {
        Pago pago = new Pago();
        pago.setMontoPagado(ajuste.montoPagado());
        pago.setFechaPago(fecha);
        pago.setDescuentoAplicado(ajuste.descuento());
        pago.setRecargo(ajuste.recargo());
        pago.setMulta(multa);
        return pagoRepository.save(pago);
    }

    private PagoResponseDTO mapToResponse(Pago pago) {
        PagoResponseDTO dto = new PagoResponseDTO();
        dto.setId(pago.getId());
        dto.setMontoPagado(pago.getMontoPagado());
        dto.setFechaPago(pago.getFechaPago());
        dto.setDescuentoAplicado(pago.getDescuentoAplicado());
        dto.setRecargo(pago.getRecargo());
        dto.setMultaId(pago.getMulta().getId());
        return dto;
    }


    private record AjusteEconomico(double descuento, double recargo, double montoPagado) {}
}
