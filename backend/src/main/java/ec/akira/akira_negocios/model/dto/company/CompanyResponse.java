package ec.akira.akira_negocios.model.dto.company;

import java.math.BigDecimal;

public record CompanyResponse(Long companyId, String name, String ruc, String address, String conventionalPhone,
        String mobilePhone, String logo, BigDecimal ivaRate, boolean trackExpiration) {
}
