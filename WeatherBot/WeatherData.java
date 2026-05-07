import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Record para almacenar los datos del clima obtenidos de la API
 * @JsonIgnoreProperties(ignoreUnknown=true) evita que Jackson falle si la API agrega nuevos campos
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WeatherData(double temperature, int weathercode) {
}
