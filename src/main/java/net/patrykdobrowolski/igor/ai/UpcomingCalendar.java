package net.patrykdobrowolski.igor.ai;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class UpcomingCalendar {

    public static final ZoneId WARSAW_ZONE = ZoneId.of("Europe/Warsaw");
    private static final Locale PL = Locale.forLanguageTag("pl-PL");
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("EEEE, yyyy-MM-dd", PL);
    private static final DateTimeFormatter FULL_NOW_FMT =
            DateTimeFormatter.ofPattern("EEEE, yyyy-MM-dd HH:mm (XXX)", PL);

    private UpcomingCalendar() {
    }

    public static String formatUpcomingWeek() {
        LocalDate today = LocalDate.now(WARSAW_ZONE);
        StringBuilder sb = new StringBuilder();
        sb.append("Dzisiaj: ").append(today.format(DAY_FMT)).append("\n");
        sb.append("Jutro: ").append(today.plusDays(1).format(DAY_FMT)).append("\n");
        sb.append("Kolejne dni:\n");
        for (int i = 2; i <= 7; i++) {
            sb.append("- ").append(today.plusDays(i).format(DAY_FMT)).append("\n");
        }
        return sb.toString().trim();
    }

    public static String formatNowWithUpcomingWeek() {
        ZonedDateTime now = ZonedDateTime.now(WARSAW_ZONE);
        return "Aktualna data i czas: " + now.format(FULL_NOW_FMT) + "\n" + formatUpcomingWeek();
    }
}