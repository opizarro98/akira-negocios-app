package ec.akira.akira_negocios.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.util.StringUtils;

import ec.akira.akira_negocios.model.entity.Person;

/**
 * Datos provisionales de un proveedor creado sin su ficha completa (por ejemplo, desde la
 * importacion de productos, donde solo se conoce el nombre de la empresa). La persona exige
 * identificacion, nombre y apellido, asi que se guardan estos marcadores hasta que el usuario
 * complete los datos en la pantalla de proveedores.
 */
public final class PendingSupplierData {

    /** Prefijo de la identificacion temporal. Ninguna cedula, RUC o pasaporte real empieza asi. */
    public static final String IDENTIFICATION_PREFIX = "PEND-";
    public static final String FIRST_NAME = "Por";
    public static final String LAST_NAME = "completar";

    public static final String MISSING_IDENTIFICATION = "RUC o cedula";
    public static final String MISSING_CONTACT = "Nombre del contacto";
    public static final String MISSING_PHONE = "Telefono";

    private PendingSupplierData() {
    }

    /** Identificacion temporal unica: "PEND-" y 10 caracteres (15 en total, el maximo de la columna). */
    public static String newIdentification() {
        return IDENTIFICATION_PREFIX
                + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
    }

    public static boolean isTemporaryIdentification(String identification) {
        return identification != null
                && identification.trim().toUpperCase(Locale.ROOT).startsWith(IDENTIFICATION_PREFIX);
    }

    /** Datos que faltan en la ficha del proveedor; vacia si esta completa. */
    public static List<String> missingData(Person person) {
        List<String> missing = new ArrayList<>();
        if (isTemporaryIdentification(person.getIdentification())) {
            missing.add(MISSING_IDENTIFICATION);
        }
        if (FIRST_NAME.equals(person.getFirstName()) && LAST_NAME.equals(person.getLastName())) {
            missing.add(MISSING_CONTACT);
        }
        if (!StringUtils.hasText(person.getMobilePhone()) && !StringUtils.hasText(person.getLandlinePhone())) {
            missing.add(MISSING_PHONE);
        }
        return missing;
    }
}
