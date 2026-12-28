package javaapplication29;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

/** Gestiona una única conexión reutilizable a MongoDB durante la ejecución. */
public class ConexionMongoDB {

    private static final String URI = "mongodb://localhost:27017";
    private static final MongoClient CLIENTE = MongoClients.create(URI);

    // Evita crear objetos de esta clase, ya que la conexión se maneja de forma estática.
    private ConexionMongoDB() {
        // Evita instanciar esta clase de utilidades.
    }

    // Devuelve la base de datos para que las demás clases puedan realizar sus operaciones.
    public static MongoDatabase obtenerConexion() {
        return CLIENTE.getDatabase("gimnasio");
    }

    // Comprueba si es posible establecer comunicación con MongoDB.
    public static void probarConexion() {
        try {
            CLIENTE.getDatabase("admin").runCommand(new Document("ping", 1));
            System.out.println("¡Conexión exitosa!");
            System.out.println("Base de datos: " + obtenerConexion().getName());
            for (String coleccion : obtenerConexion().listCollectionNames()) {
                System.out.println("Colección: " + coleccion);
            }
        } catch (Exception e) {
            System.err.println("Error de conexión: " + e.getMessage());
        }
    }

    /** Cierra la conexión cuando la aplicación termina, si se necesita explícitamente. */
    // Cierra el cliente para liberar los recursos utilizados por la conexión.
    public static void cerrarConexion() {
        CLIENTE.close();
    }
}
