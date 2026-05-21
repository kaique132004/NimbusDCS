package br.edu.dcs.service.bsm;

import br.edu.dcs.model.Baggage;
import br.edu.dcs.model.BoardingPass;
import br.edu.dcs.model.bsm.BsmMessage;
import br.edu.dcs.model.bsm.BsmMessageType;

import java.time.format.DateTimeFormatter;

/**
 * Gerador de BSM no formato IATA Type-B (AHM — Airport Handling Manual).
 *
 * Estrutura do BSM conforme IATA Resolution 740:
 *   .DESTINATION DDHHMMSSZ
 *   MASTER
 *   .VERSION
 *   número
 *   .TAG
 *   prefixo
 *   .FLIGHT_INFO
 *   companhia+numero/data/classe/origem/destino
 *   .PASSENGER
 *   SOBRENOME/NOME
 *   .FOID (Form of Identification)
 *   PNR
 *   .SEAT
 *   assento
 *   .SEQUENCE
 *   número sequencial
 */
public class BsmGenerator {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("ddMMM").withLocale(java.util.Locale.ENGLISH);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("ddHHmmss");

    /**
     * Gera BSM padrão ao fazer check-in de bagagem.
     */
    public BsmMessage generateBsm(Baggage baggage, BoardingPass bp) {
        String tag = formatTag(baggage.getTagNumber());
        char clsChar = seatClassChar(bp.getSeatClass());
        String date  = bp.getDeparture().format(DATE_FMT).toUpperCase();
        String time  = bp.getDeparture().format(TIME_FMT);

        String raw = buildRaw(BsmMessageType.BSM, tag, bp, clsChar, date, time, null, null);

        return BsmMessage.builder()
                .tagNumber(baggage.getTagNumber())
                .type(BsmMessageType.BSM)
                .version(1)
                .airline(extractAirline(bp.getFlightNumber()))
                .flightNumber(bp.getFlightNumber())
                .departureDate(bp.getDeparture().toLocalDate())
                .origin(bp.getOrigin())
                .destination(bp.getDestination())
                .passengerName(bp.getPassengerName())
                .pnr(bp.getPnr())
                .seat(bp.getSeat())
                .seatClass(clsChar)
                .sequenceNumber(bp.getSequenceNumber())
                .rawMessage(raw)
                .build();
    }

    /**
     * Gera BPM — Baggage Pilfer Message (extravio/avaria).
     * Conforme IATA AHM 751.
     */
    public BsmMessage generateBpm(Baggage baggage, BoardingPass bp, String reason, String location) {
        String tag = formatTag(baggage.getTagNumber());
        char clsChar = seatClassChar(bp.getSeatClass());
        String date  = bp.getDeparture().format(DATE_FMT).toUpperCase();
        String time  = bp.getDeparture().format(TIME_FMT);

        String raw = buildRaw(BsmMessageType.BPM, tag, bp, clsChar, date, time, reason, location);

        return BsmMessage.builder()
                .tagNumber(baggage.getTagNumber())
                .type(BsmMessageType.BPM)
                .version(1)
                .airline(extractAirline(bp.getFlightNumber()))
                .flightNumber(bp.getFlightNumber())
                .departureDate(bp.getDeparture().toLocalDate())
                .origin(bp.getOrigin())
                .destination(bp.getDestination())
                .passengerName(bp.getPassengerName())
                .pnr(bp.getPnr())
                .seat(bp.getSeat())
                .seatClass(clsChar)
                .sequenceNumber(bp.getSequenceNumber())
                .bpmReason(reason)
                .bpmLocation(location)
                .rawMessage(raw)
                .build();
    }

    /** Gera BUM — Baggage Update Message (atualização de status). */
    public BsmMessage generateBum(Baggage baggage, BoardingPass bp, String newStatus) {
        String tag   = formatTag(baggage.getTagNumber());
        char clsChar = seatClassChar(bp.getSeatClass());
        String date  = bp.getDeparture().format(DATE_FMT).toUpperCase();
        String time  = bp.getDeparture().format(TIME_FMT);

        String raw = buildRaw(BsmMessageType.BUM, tag, bp, clsChar, date, time, newStatus, null);

        return BsmMessage.builder()
                .tagNumber(baggage.getTagNumber())
                .type(BsmMessageType.BUM)
                .version(1)
                .airline(extractAirline(bp.getFlightNumber()))
                .flightNumber(bp.getFlightNumber())
                .departureDate(bp.getDeparture().toLocalDate())
                .origin(bp.getOrigin())
                .destination(bp.getDestination())
                .passengerName(bp.getPassengerName())
                .pnr(bp.getPnr())
                .seat(bp.getSeat())
                .seatClass(clsChar)
                .sequenceNumber(bp.getSequenceNumber())
                .rawMessage(raw)
                .build();
    }

    private String buildRaw(BsmMessageType type, String tag, BoardingPass bp,
                            char clsChar, String date, String time,
                            String extra1, String extra2) {
        String airline = extractAirline(bp.getFlightNumber());
        StringBuilder sb = new StringBuilder();
        sb.append(".").append(bp.getDestination()).append("DCSGRU ").append(time).append("Z\n");
        sb.append(type.name()).append("\n");
        sb.append(".VERSION\n1\n");
        sb.append(".TAG\n").append(tag).append("\n");
        sb.append(".IATA_TAG\n").append(bp.getSequenceNumber()).append(tag).append("\n");
        sb.append(".FLIGHT_INFO\n")
          .append(airline).append(extractFlightNum(bp.getFlightNumber()))
          .append("/").append(date)
          .append("/").append(clsChar)
          .append("/").append(bp.getOrigin())
          .append("/").append(bp.getDestination()).append("\n");
        sb.append(".PASSENGER\n").append(bp.getPassengerName()).append("\n");
        sb.append(".FOID\n").append(bp.getPnr()).append("\n");
        sb.append(".SEAT\n").append(bp.getSeat()).append("\n");
        sb.append(".SEQUENCE\n").append(bp.getSequenceNumber()).append("\n");

        if (type == BsmMessageType.BPM) {
            sb.append(".BPM_REASON\n").append(extra1 != null ? extra1 : "UNKNOWN").append("\n");
            if (extra2 != null) sb.append(".BPM_LOCATION\n").append(extra2).append("\n");
        }
        if (type == BsmMessageType.BUM && extra1 != null) {
            sb.append(".UPDATE_STATUS\n").append(extra1).append("\n");
        }
        sb.append(".END\n");
        return sb.toString();
    }

    /** Tag de bagagem: prefixo 3 dígitos + 8 dígitos (padrão IATA AHM) */
    private String formatTag(String tagNumber) {
        if (tagNumber.length() <= 10) return tagNumber;
        String digits = tagNumber.replaceAll("[^0-9]", "");
        if (digits.length() >= 10)
            return digits.substring(0, 3) + digits.substring(digits.length() - 7);
        return digits;
    }

    private char seatClassChar(br.edu.dcs.model.SeatClass sc) {
        return switch (sc) {
            case FIRST    -> 'F';
            case BUSINESS -> 'C';
            default       -> 'Y';
        };
    }

    private String extractAirline(String flightNumber) {
        if (flightNumber == null || flightNumber.length() < 2) return "  ";
        // Suporte a prefixos de 2 letras (LA, G3, AD) e 2 letras + digit
        int i = 0;
        while (i < flightNumber.length() && !Character.isDigit(flightNumber.charAt(i))) i++;
        return flightNumber.substring(0, i);
    }

    private String extractFlightNum(String flightNumber) {
        if (flightNumber == null) return "";
        int i = 0;
        while (i < flightNumber.length() && !Character.isDigit(flightNumber.charAt(i))) i++;
        return flightNumber.substring(i);
    }
}
