package javaapplication29;

import com.mongodb.client.model.Sorts;
import javax.swing.JComboBox;
import org.bson.Document;

/**
 * Funciones para llenar y leer los ComboBox de Cliente y Entrenador.
 * Cada elemento de la lista se muestra como "ID - Nombre", por ejemplo "7 - Ana Gómez".
 */
public class ListasCombo {

    // Evita instanciar esta clase: solo tiene métodos estáticos.
    private ListasCombo() {
    }

    // Llena el ComboBox con todos los clientes guardados en MongoDB.
    public static void cargarClientes(JComboBox<String> combo) {
        cargar(combo, "clientes");
    }

    // Llena el ComboBox con todos los entrenadores guardados en MongoDB.
    public static void cargarEntrenadores(JComboBox<String> combo) {
        cargar(combo, "entrenadores");
    }

    // Lee la colección indicada y agrega un elemento "ID - Nombre" por cada documento.
    private static void cargar(JComboBox<String> combo, String nombreColeccion) {
        combo.removeAllItems();
        for (Document doc : ConexionMongoDB.obtenerConexion().getCollection(nombreColeccion)
                .find().sort(Sorts.ascending("_id"))) {
            combo.addItem(doc.get("_id") + " - " + doc.get("nombre"));
        }
        combo.setSelectedIndex(-1); // al inicio no hay nada elegido
    }

    // Devuelve el ID del elemento elegido (el número antes del " - "), o null si no hay nada elegido.
    public static Integer obtenerId(JComboBox<String> combo) {
        Object elegido = combo.getSelectedItem();
        if (elegido == null) return null;
        String texto = elegido.toString();
        return Integer.valueOf(texto.substring(0, texto.indexOf(" - ")).trim());
    }

    // Elige en el ComboBox el elemento que tiene ese ID.
    // Si el ID ya no está en la lista, deja el ComboBox sin elegir y devuelve false.
    public static boolean seleccionarPorId(JComboBox<String> combo, String id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).startsWith(id + " - ")) {
                combo.setSelectedIndex(i);
                return true;
            }
        }
        combo.setSelectedIndex(-1);
        return false;
    }
}
