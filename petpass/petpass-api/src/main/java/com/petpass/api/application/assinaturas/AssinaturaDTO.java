package com.petpass.api.application.assinaturas;

import com.petpass.api.domain.entity.Assinatura;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record AssinaturaDTO(UUID id, String planoCodigo, String status, LocalDate inicio, LocalDate fim,
                            BigDecimal precoMensal, Short vouchersMes) {

    public static AssinaturaDTO de(Assinatura a) {
        return new AssinaturaDTO(a.getId(), a.getPlanoCodigo(), a.getStatus().name(), a.getInicio(), a.getFim(),
                a.getPrecoAplicado(), a.getVouchersMesAplicado());
    }
}
