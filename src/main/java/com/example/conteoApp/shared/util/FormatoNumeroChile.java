package com.example.conteoApp.shared.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class FormatoNumeroChile {
    private FormatoNumeroChile() { }

    public static String formatear(BigDecimal valor) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.forLanguageTag("es-CL"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        DecimalFormat format = new DecimalFormat("#,##0.00#", symbols);
        format.setGroupingUsed(true);
        return format.format(valor == null ? BigDecimal.ZERO : valor);
    }
}
