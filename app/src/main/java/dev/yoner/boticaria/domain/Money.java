package dev.yoner.boticaria.domain;

/** Formatea montos en pesos colombianos enteros sin depender del {@code Locale} del sistema. */
public final class Money {

    private Money() {
    }

    /**
     * Formatea pesos enteros con punto de miles y un espacio normal tras el signo:
     * {@code 12900 -> "$ 12.900"}, {@code 0 -> "$ 0"}, {@code -5000 -> "-$ 5.000"}.
     */
    public static String format(long pesos) {
        boolean negative = pesos < 0;
        long abs = negative ? -pesos : pesos;
        String digits = Long.toString(abs);
        StringBuilder result = new StringBuilder(digits.length() + digits.length() / 3 + 3);
        if (negative) {
            result.append('-');
        }
        result.append("$ ");
        int len = digits.length();
        for (int i = 0; i < len; i++) {
            if (i > 0 && (len - i) % 3 == 0) {
                result.append('.');
            }
            result.append(digits.charAt(i));
        }
        return result.toString();
    }
}
