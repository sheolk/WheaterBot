import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

/**
 * WeatherBot - Aplicación para consultar el clima usando HttpClient y Jackson
 */
public class WeatherBot {
    
    // Mapa de ciudades con sus coordenadas
    private static final Map<String, String> CIUDADES = Map.of(
        "Bogota", "4.71,-74.07",
        "Medellin", "6.25,-75.56", 
        "Cali", "3.43,-76.52",
        "Barranquilla", "10.97,-74.80"
    );
    
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        
        System.out.println("=== WEATHER BOT - CONSULTA DEL CLIMA ===");
        System.out.println();
        
        boolean continuar = true;
        
        while (continuar) {
            // Mostrar ciudades disponibles
            System.out.println("Ciudades disponibles:");
            int i = 1;
            for (String ciudad : CIUDADES.keySet()) {
                System.out.println(i + ". " + ciudad);
                i++;
            }
            System.out.println("0. Salir");
            System.out.println();
            
            // Pedir selección al usuario
            System.out.print("Selecciona una ciudad (0-" + (CIUDADES.size()) + "): ");
            
            if (!scanner.hasNextLine()) {
                // No hay más entrada disponible, salir del programa
                continuar = false;
                System.out.println();
                System.out.println("¡Gracias por usar WeatherBot!");
                continue;
            }
            
            String seleccion = scanner.nextLine().trim();
            
            // Verificar si quiere salir
            if (seleccion.equals("0")) {
                continuar = false;
                System.out.println("¡Gracias por usar WeatherBot!");
                continue;
            }
            
            // Obtener el nombre de la ciudad basado en el número seleccionado
            String ciudad = obtenerCiudadPorNumero(seleccion);
            
            if (ciudad == null) {
                System.out.println("Selección no válida. Por favor intenta de nuevo.");
                System.out.println();
                continue;
            }
            
            try {
                // Obtener coordenadas y consultar el clima
                String coordenadas = CIUDADES.get(ciudad);
                String[] coords = coordenadas.split(",");
                double lat = Double.parseDouble(coords[0]);
                double lon = Double.parseDouble(coords[1]);
                
                WeatherData clima = obtenerClima(lat, lon);
                
                // Mostrar resultados
                System.out.println();
                System.out.println("=== CLIMA ACTUAL EN " + ciudad.toUpperCase() + " ===");
                System.out.printf("Temperatura: %.1f°C%n", clima.temperature());
                System.out.printf("Condición: %s%n", interpretarCodigo(clima.weathercode()));
                System.out.println();
                
            } catch (IOException e) {
                System.err.println("Error de E/S al consultar el clima: " + e.getMessage());
            } catch (InterruptedException e) {
                System.err.println("La consulta fue interrumpida: " + e.getMessage());
                Thread.currentThread().interrupt(); // Restaurar el estado de interrupción
            } catch (Exception e) {
                System.err.println("Error inesperado: " + e.getMessage());
            }
        }
        
        scanner.close();
    }
    
    /**
     * Obtiene el nombre de la ciudad basado en el número seleccionado por el usuario
     */
    private static String obtenerCiudadPorNumero(String seleccion) {
        try {
            int numero = Integer.parseInt(seleccion);
            if (numero == 0) {
                return null;
            }
            
            int i = 1;
            for (String ciudad : CIUDADES.keySet()) {
                if (i == numero) {
                    return ciudad;
                }
                i++;
            }
            return null;
        } catch (NumberFormatException e) {
            // Si el usuario escribió el nombre directamente
            if (CIUDADES.containsKey(seleccion)) {
                return seleccion;
            }
            return null;
        }
    }
    
    
    /**
     * Consulta el clima usando la API de Open-Meteo
     */
    private static WeatherData obtenerClima(double lat, double lon) throws IOException, InterruptedException {
        // Construir URL de la API usando Locale.US para usar punto como separador decimal
        String url = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current_weather=true&timezone=auto",
            lat, lon
        );
        
        // Crear cliente HTTP
        HttpClient client = HttpClient.newHttpClient();
        
        // Crear solicitud HTTP
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .GET()
            .build();
        
        // Enviar solicitud y obtener respuesta
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        
        if (response.statusCode() != 200) {
            throw new IOException("La API retornó código de estado: " + response.statusCode());
        }
        
        // Parsear respuesta JSON con Jackson
        ObjectMapper mapper = new ObjectMapper();
        JsonNode rootNode = mapper.readTree(response.body());
        
        // La API puede devolver un array o un objeto, manejar ambos casos
        JsonNode weatherNode;
        if (rootNode.isArray()) {
            // Si es un array, tomar el primer elemento
            weatherNode = rootNode.get(0);
        } else {
            // Si es un objeto, usarlo directamente
            weatherNode = rootNode;
        }
        
        // Extraer datos del clima actual
        JsonNode currentWeather = weatherNode.get("current_weather");
        if (currentWeather == null) {
            throw new IOException("No se encontró 'current_weather' en la respuesta");
        }
        
        double temperature = currentWeather.get("temperature").asDouble();
        int weathercode = currentWeather.get("weathercode").asInt();
        
        return new WeatherData(temperature, weathercode);
    }
    
    /**
     * Interpreta el código del clima y retorna una descripción en español
     * Códigos WMO (World Meteorological Organization)
     */
    private static String interpretarCodigo(int codigo) {
        if (codigo == 0) {
            return "Despejado";
        } else if (codigo >= 1 && codigo <= 3) {
            return "Nublado parcial";
        } else if (codigo >= 45 && codigo <= 48) {
            return "Niebla";
        } else if (codigo >= 51 && codigo <= 55) {
            return "Llovizna";
        } else if (codigo >= 61 && codigo <= 65) {
            return "Lluvia";
        } else if (codigo >= 71 && codigo <= 75) {
            return "Nieve";
        } else if (codigo >= 80 && codigo <= 82) {
            return "Chubascos";
        } else if (codigo >= 95 && codigo <= 99) {
            return "Tormenta";
        } else {
            return "Condición desconocida (código: " + codigo + ")";
        }
    }
}
