package br.edu.dcs.service.bsm;

import br.edu.dcs.model.bsm.BsmMessage;
import br.edu.dcs.model.bsm.BsmMessageType;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Parser de mensagens BSM no formato IATA Type-B.
 * Suporta BSM, BPM, BUM e BNS.
 */
public class BsmParser {
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("ddMMM", Locale.ENGLISH);

    /**
     * Faz o parse de uma mensagem BSM em texto livre (Type-B).
     *
     * @throws BsmParseException se a mensagem for inválida
     */
    public BsmMessage parse(String rawText) {
        if (rawText == null || rawText.isBlank())
            throw new BsmParseException("Mensagem vazia.");

        Map<String, String> fields = tokenize(rawText);
        BsmMessageType type = detectType(rawText);

        BsmMessage.Builder b = BsmMessage.builder()
                .type(type)
                .version(parseInt(fields.getOrDefault("VERSION", "1")))
                .rawMessage(rawText);

        String tag = fields.get("TAG");
        if (tag == null || tag.isBlank())
            throw new BsmParseException("Campo .TAG ausente ou vazio.");
        b.tagNumber(tag.trim());

        String flightInfo = fields.get("FLIGHT_INFO");
        if (flightInfo != null) parseFlightInfo(flightInfo.trim(), b);

        b.passengerName(fields.getOrDefault("PASSENGER", "").trim());
        b.pnr(fields.getOrDefault("FOID", "").trim());
        b.seat(fields.getOrDefault("SEAT", "").trim());
        b.sequenceNumber(fields.getOrDefault("SEQUENCE", "").trim());

        if (type == BsmMessageType.BPM) {
            b.bpmReason(fields.getOrDefault("BPM_REASON", "").trim());
            b.bpmLocation(fields.getOrDefault("BPM_LOCATION", "").trim());
        }

        return b.build();
    }

    /**
     * Tokeniza o texto em pares chave→valor usando as marcações .CAMPO.
     */
    private Map<String, String> tokenize(String text) {
        Map<String, String> map = new HashMap<>();
        String[] lines = text.split("\\r?\\n");
        String currentKey = null;
        StringBuilder currentVal = new StringBuilder();

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith(".") && !trimmed.startsWith(".END")) {
                if (currentKey != null)
                    map.put(currentKey, currentVal.toString().trim());
                currentKey = trimmed.substring(1).toUpperCase();
                currentVal = new StringBuilder();
            } else if (currentKey != null && !trimmed.isEmpty()
                    && !trimmed.equals("BSM") && !trimmed.equals("BPM")
                    && !trimmed.equals("BUM") && !trimmed.equals("BNS")) {
                if (currentVal.length() > 0) currentVal.append("\n");
                currentVal.append(trimmed);
            }
        }
        if (currentKey != null) map.put(currentKey, currentVal.toString().trim());
        return map;
    }

    /**
     * Detecta o tipo da mensagem pela linha de cabeçalho.
     */
    private BsmMessageType detectType(String text) {
        for (String line : text.split("\\r?\\n")) {
            String t = line.trim().toUpperCase();
            for (BsmMessageType type : BsmMessageType.values())
                if (t.equals(type.name())) return type;
        }
        return BsmMessageType.BSM;
    }

    /**
     * Parse do bloco FLIGHT_INFO: "LA3456/14MAY/Y/GRU/GIG"
     */
    private void parseFlightInfo(String info, BsmMessage.Builder b) {
        String[] parts = info.split("/");
        if (parts.length < 1) return;

        // Extrai cia e número de voo
        String fn = parts[0].trim();
        int i = 0;
        while (i < fn.length() && !Character.isDigit(fn.charAt(i))) i++;
        b.airline(fn.substring(0, i));
        b.flightNumber(fn);

        if (parts.length > 1) {
            try { b.departureDate(LocalDate.parse(parts[1].trim(), DATE_FMT)); }
            catch (Exception ignored) {}
        }
        if (parts.length > 2 && !parts[2].isBlank())
            b.seatClass(parts[2].trim().charAt(0));
        if (parts.length > 3) b.origin(parts[3].trim());
        if (parts.length > 4) b.destination(parts[4].trim());
    }

    private int parseInt(String s) {
        try { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { return 1; }
    }

    public static class BsmParseException extends RuntimeException {
        public BsmParseException(String msg) { super(msg); }
    }
}
