package net.patrykdobrowolski.majster.tools;

import tools.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Locale;

@Component
public class WeatherTool implements AITool {

    private static final Logger log = LoggerFactory.getLogger(WeatherTool.class);

    private final RestClient restClient;
    private final double defaultLatitude;
    private final double defaultLongitude;
    private final String timezone;

    public WeatherTool(
            RestClient.Builder restClientBuilder,
            @Value("${weather.default-latitude:53.0138}") double defaultLatitude,
            @Value("${weather.default-longitude:18.5984}") double defaultLongitude,
            @Value("${weather.timezone:Europe/Warsaw}") String timezone) {
        this.restClient = restClientBuilder
                .baseUrl("https://api.open-meteo.com")
                .build();
        this.defaultLatitude = defaultLatitude;
        this.defaultLongitude = defaultLongitude;
        this.timezone = timezone;
    }

    @Tool(description = """
            Returns current weather conditions and a short hourly forecast (temperature,
            apparent temperature, precipitation, wind speed, and WMO weather code) for given
            latitude and longitude, or default location if omitted.
            """)
    public String getWeather(
            @ToolParam(description = "Latitude in decimal degrees (optional, defaults to configured location)", required = false) Double latitude,
            @ToolParam(description = "Longitude in decimal degrees (optional, defaults to configured location)", required = false) Double longitude) {
        double lat = latitude != null ? latitude : defaultLatitude;
        double lon = longitude != null ? longitude : defaultLongitude;

        log.info("Pobieranie prognozy pogody z Open-Meteo dla ({}, {})", lat, lon);

        try {
            JsonNode root = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v1/forecast")
                            .queryParam("latitude", String.format(Locale.US, "%.4f", lat))
                            .queryParam("longitude", String.format(Locale.US, "%.4f", lon))
                            .queryParam("current", "temperature_2m,apparent_temperature,precipitation,wind_speed_10m,weather_code")
                            .queryParam("hourly", "temperature_2m,precipitation_probability,precipitation,wind_speed_10m,weather_code")
                            .queryParam("timezone", timezone)
                            .queryParam("forecast_days", 2)
                            .build())
                    .retrieve()
                    .body(JsonNode.class);

            if (root == null) {
                return "Brak danych pogodowych z Open-Meteo.";
            }

            return root.toPrettyString();
        } catch (Exception e) {
            log.warn("Błąd podczas pobierania pogody z Open-Meteo: {}", e.getMessage());
            return "Nie udało się pobrać prognozy pogody: " + e.getMessage();
        }
    }
}