/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package javaapplication29;

import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Accumulators;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.UnwindOptions;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import org.bson.Document;
import org.bson.conversions.Bson;

/**
 * Pantalla de CONSULTAS.
 *
 * El usuario elige una consulta de la lista, escribe (si hace falta) uno o dos
 * valores y pulsa "Consultar". El resultado se muestra en la tabla.
 *
 * Para agregar una consulta nueva:
 *   1) Agregar el texto en la lista desplegable (cmbConsulta) desde la pestaña Design.
 *   2) Agregar su fila en PARAMETROS (misma posición que en la lista).
 *   3) Agregar su "case" en el método consultar().
 */
public class MenuConsultas extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(MenuConsultas.class.getName());

    private DefaultTableModel modeloTabla;

    /**
     * Qué pide cada consulta, en el mismo orden que la lista desplegable:
     * { etiqueta del valor 1, etiqueta del valor 2, texto de ayuda }.
     * Si una etiqueta es null, esa consulta no necesita ese valor.
     */
    private static final String[][] PARAMETROS = {
        /* 0 */ {null, null, "No necesita datos: muestra los clientes con estado Activo."},
        /* 1 */ {"Nombre :", null, "Escribe una parte del nombre (no importan las mayúsculas)."},
        /* 2 */ {"Edad mínima :", "Edad máxima :", "Escribe dos números enteros, por ejemplo 18 y 30."},
        /* 3 */ {"Objetivo :", null, "Escribe una palabra del objetivo, por ejemplo: peso."},
        /* 4 */ {"Especialidad :", null, "Escribe una parte de la especialidad, por ejemplo: yoga."},
        /* 5 */ {"Años mínimos :", null, "Muestra los entrenadores con esa experiencia o más."},
        /* 6 */ {"Tipo :", null, "Escribe una parte del tipo de membresía, por ejemplo: mensual."},
        /* 7 */ {"Precio mayor a :", null, "Muestra solo las membresías activas más caras que ese precio."},
        /* 8 */ {null, null, "Une Membresías con Clientes para ver a quién pertenece cada una."},
        /* 9 */ {"Cliente ID :", null, "Escribe el ID del cliente (lo ves en la pantalla Clientes)."},
        /* 10 */ {"Entrenador ID :", null, "Escribe el ID del entrenador (lo ves en la pantalla Entrenadores)."},
        /* 11 */ {null, null, "Agrupa las membresías activas por tipo: cantidad, total y promedio."},
        /* 12 */ {null, null, "Cuenta cuántos planes de entrenamiento tiene cada entrenador."},
        /* 13 */ {null, null, "Muestra cada entrenador con sus clientes y el plan de cada uno."},
        /* 14 */ {"Entrenador :", null, "Escribe parte del nombre del entrenador, por ejemplo: Miguel."},
        /* 15 */ {"Máquina :", null, "Escribe parte del nombre de la máquina o herramienta, por ejemplo: caminadora."},
        /* 16 */ {null, null, "Cuenta en cuántos planes se usa cada máquina o herramienta."},
        /* 17 */ {"Tipo :", null, "Escribe una parte del tipo de máquina, por ejemplo: cardio, fuerza."},
        /* 18 */ {"Estado :", null, "Escribe una parte del estado, por ejemplo: mantenimiento."},
        /* 19 */ {null, null, "Une Máquinas con Planes para ver cuántos planes usa cada máquina."},
        /* 20 */ {null, null, "Agrupa las máquinas por tipo: modelos y unidades totales."}
    };

    public MenuConsultas() {
        initComponents();
        setLocationRelativeTo(null);

        modeloTabla = (DefaultTableModel) tblResultados.getModel();
        modeloTabla.setRowCount(0);
        tblResultados.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblResultados.setRowHeight(24);
        tblResultados.setDefaultEditor(Object.class, null); // las celdas solo se leen

        if (cmbConsulta.getItemCount() != PARAMETROS.length) {
            logger.warning("La lista de consultas y el arreglo PARAMETROS no tienen la misma cantidad de elementos.");
        }

        configurarEventos();
        actualizarCamposSegunConsulta();

        // Al cerrar esta ventana, vuelve a mostrarse el menú principal
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                for (java.awt.Frame f : java.awt.Frame.getFrames()) {
                    if (f instanceof MenuPrincipal) f.setVisible(true);
                }
            }
        });
    }

    // Configura los eventos de los botones y los campos de consulta.
    private void configurarEventos() {
        btnConsultar.addActionListener(e -> consultar());
        btnLimpiar.addActionListener(e -> limpiar());
        btnVolver.addActionListener(e -> dispose());
        cmbConsulta.addActionListener(e -> actualizarCamposSegunConsulta());
        // Pulsar Enter dentro de un campo también ejecuta la consulta
        tfParam1.addActionListener(e -> consultar());
        tfParam2.addActionListener(e -> consultar());
    }

    // ------------------------------------------------------------------
    //  Control de la pantalla
    // ------------------------------------------------------------------

    /** Cambia las etiquetas y habilita solo los campos que la consulta elegida necesita. */
    // Ajusta los campos visibles según el tipo de consulta elegido.
    private void actualizarCamposSegunConsulta() {
        int q = cmbConsulta.getSelectedIndex();
        if (q < 0 || q >= PARAMETROS.length) return;
        String[] p = PARAMETROS[q];

        lblParam1.setText(p[0] == null ? " " : p[0]);
        lblParam2.setText(p[1] == null ? " " : p[1]);
        tfParam1.setEnabled(p[0] != null);
        tfParam2.setEnabled(p[1] != null);
        tfParam1.setText("");
        tfParam2.setText("");
        lblAyuda.setText(p[2]);

        panelConsulta.revalidate();
        panelConsulta.repaint();
        if (p[0] != null) tfParam1.requestFocusInWindow();
    }

    private void limpiar() {
        tfParam1.setText("");
        tfParam2.setText("");
        modeloTabla.setRowCount(0);
        lblResultados.setText("Elige una consulta y pulsa Consultar.");
        tblResultados.clearSelection();
        if (tfParam1.isEnabled()) tfParam1.requestFocusInWindow();
    }

    /** Lee la consulta elegida y los valores escritos, y llama al método que la realiza. */
    // Identifica la consulta seleccionada y ejecuta el método correspondiente.
    private void consultar() {
        int q = cmbConsulta.getSelectedIndex();
        if (q < 0 || q >= PARAMETROS.length) return;

        String v1 = tfParam1.getText().trim();
        String v2 = tfParam2.getText().trim();

        if (PARAMETROS[q][0] != null && v1.isEmpty()) {
            mostrarError("Escribe un valor en el campo \"" + quitarDosPuntos(PARAMETROS[q][0]) + "\".");
            return;
        }
        if (PARAMETROS[q][1] != null && v2.isEmpty()) {
            mostrarError("Escribe un valor en el campo \"" + quitarDosPuntos(PARAMETROS[q][1]) + "\".");
            return;
        }

        try {
            switch (q) {
                case 0:
                    consultarClientes(Filters.eq("activo", true));
                    break;
                case 1:
                    consultarClientes(Filters.regex("nombre", contiene(v1)));
                    break;
                case 2:
                    int edadMin = leerEntero(v1, "Edad mínima");
                    int edadMax = leerEntero(v2, "Edad máxima");
                    if (edadMin > edadMax) {
                        mostrarError("La edad mínima no puede ser mayor que la máxima.");
                        return;
                    }
                    consultarClientes(Filters.and(Filters.gte("edad", edadMin), Filters.lte("edad", edadMax)));
                    break;
                case 3:
                    consultarClientes(Filters.regex("objetivos", contiene(v1)));
                    break;
                case 4:
                    consultarEntrenadores(Filters.regex("especialidad", contiene(v1)));
                    break;
                case 5:
                    consultarEntrenadores(Filters.gte("experiencia", leerEntero(v1, "Años mínimos")));
                    break;
                case 6:
                    consultarMembresias(Filters.regex("tipo", contiene(v1)));
                    break;
                case 7:
                    consultarMembresias(Filters.and(
                            Filters.eq("activa", true),
                            Filters.gt("precio", leerNumero(v1, "Precio"))));
                    break;
                case 8:
                    consultarMembresiasConCliente();
                    break;
                case 9:
                    consultarPlanes("clienteId", leerEntero(v1, "Cliente ID"));
                    break;
                case 10:
                    consultarPlanes("entrenadorId", leerEntero(v1, "Entrenador ID"));
                    break;
                case 11:
                    resumenIngresosPorTipo();
                    break;
                case 12:
                    resumenPlanesPorEntrenador();
                    break;
                case 13:
                    consultarClientesPorEntrenador(Filters.empty());
                    break;
                case 14:
                    consultarClientesPorEntrenador(Filters.regex("nombre", contiene(v1)));
                    break;
                case 15:
                    consultarPlanesConFiltro(Filters.regex("maquinas", contiene(v1)));
                    break;
                case 16:
                    resumenUsoDeMaquinas();
                    break;
                case 17:
                    consultarMaquinas(Filters.regex("tipo", contiene(v1)));
                    break;
                case 18:
                    consultarMaquinas(Filters.regex("estado", contiene(v1)));
                    break;
                case 19:
                    consultarMaquinasConPlanes();
                    break;
                case 20:
                    resumenMaquinasPorTipo();
                    break;
                default:
                    break;
            }
        } catch (IllegalArgumentException e) {
            mostrarError(e.getMessage()); // número mal escrito
        } catch (Exception e) {
            mostrarError("No se pudo realizar la consulta:\n" + e.getMessage()
                    + "\n\nVerifica que MongoDB esté iniciado.");
        }
    }

    // ------------------------------------------------------------------
    //  Consultas con find() y un filtro
    // ------------------------------------------------------------------

    // Busca clientes aplicando el filtro recibido y muestra el resultado.
    private void consultarClientes(Bson filtro) {
        prepararColumnas("ID", "Nombre", "Edad", "Teléfono", "Correo", "Objetivos", "Activo");
        for (Document doc : db().getCollection("clientes").find(filtro).sort(Sorts.ascending("_id"))) {
            Object contacto = doc.get("contacto");
            String telefono;
            String correo = "";
            if (contacto instanceof Document) {
                telefono = texto(((Document) contacto).get("telefono"));
                correo = texto(((Document) contacto).get("correo"));
            } else {
                telefono = texto(contacto);
            }
            modeloTabla.addRow(new Object[]{
                doc.get("_id"), doc.get("nombre"), doc.get("edad"),
                telefono, correo, listaATexto(doc.get("objetivos")),
                siNo(doc.get("activo"))
            });
        }
        terminarConsulta(modeloTabla.getRowCount());
    }

    // Busca entrenadores que coincidan con los criterios indicados.
    private void consultarEntrenadores(Bson filtro) {
        prepararColumnas("ID", "Nombre", "Experiencia", "Especialidad", "Horario", "Certificaciones", "Activo");
        for (Document doc : db().getCollection("entrenadores").find(filtro).sort(Sorts.ascending("_id"))) {
            modeloTabla.addRow(new Object[]{
                doc.get("_id"), doc.get("nombre"), doc.get("experiencia"),
                doc.get("especialidad"), rangoATexto(doc.get("horario"), "entrada", "salida"),
                listaATexto(doc.get("certificaciones")), siNo(doc.get("activo"))
            });
        }
        terminarConsulta(modeloTabla.getRowCount());
    }

    // Recupera las membresías que cumplen con el filtro de búsqueda.
    private void consultarMembresias(Bson filtro) {
        prepararColumnas("ID", "Cliente ID", "Tipo", "Precio", "Duración (meses)", "Beneficios", "Horario", "Activa");
        for (Document doc : db().getCollection("membresias").find(filtro).sort(Sorts.ascending("_id"))) {
            modeloTabla.addRow(new Object[]{
                doc.get("_id"), doc.get("clienteId"), doc.get("tipo"),
                doc.get("precio"), doc.get("duracionMeses"),
                listaATexto(doc.get("beneficios")),
                rangoATexto(doc.get("horarios"), "inicio", "fin"),
                siNo(doc.get("activa"))
            });
        }
        terminarConsulta(modeloTabla.getRowCount());
    }

    // ------------------------------------------------------------------
    //  Consultas con aggregate() ($lookup = unir colecciones, $group = agrupar)
    // ------------------------------------------------------------------

    /** Membresías junto con el nombre de su cliente (unión membresias + clientes). */
    // Relaciona las membresías con sus clientes para mostrar ambos datos.
    private void consultarMembresiasConCliente() {
        prepararColumnas("ID", "Cliente ID", "Cliente", "Tipo", "Precio", "Duración (meses)", "Activa");
        List<Bson> pasos = Arrays.asList(
                Aggregates.lookup("clientes", "clienteId", "_id", "cliente"),
                Aggregates.sort(Sorts.ascending("_id")));
        for (Document doc : db().getCollection("membresias").aggregate(pasos)) {
            modeloTabla.addRow(new Object[]{
                doc.get("_id"), doc.get("clienteId"), primerNombre(doc.get("cliente")),
                doc.get("tipo"), doc.get("precio"), doc.get("duracionMeses"),
                siNo(doc.get("activa"))
            });
        }
        terminarConsulta(modeloTabla.getRowCount());
    }

    /** Planes de un cliente o de un entrenador, con los nombres de ambos. */
    // Busca planes de entrenamiento según el campo y el ID proporcionados.
    private void consultarPlanes(String campoFiltro, int id) {
        consultarPlanesConFiltro(Filters.eq(campoFiltro, id));
    }

    /** Planes que cumplen un filtro, con el nombre del cliente, del entrenador y las máquinas. */
    // Muestra los planes filtrados junto con sus máquinas y ejercicios.
    private void consultarPlanesConFiltro(Bson filtro) {
        prepararColumnas("ID", "Plan", "Cliente", "Entrenador", "Fecha inicio", "Activo", "Máquinas", "Ejercicios");
        List<Bson> pasos = Arrays.asList(
                Aggregates.match(filtro),
                Aggregates.lookup("clientes", "clienteId", "_id", "cliente"),
                Aggregates.lookup("entrenadores", "entrenadorId", "_id", "entrenador"),
                Aggregates.sort(Sorts.ascending("_id")));
        for (Document doc : db().getCollection("plan_entrenamientos").aggregate(pasos)) {
            modeloTabla.addRow(new Object[]{
                doc.get("_id"), doc.get("nombrePlan"),
                primerNombre(doc.get("cliente")), primerNombre(doc.get("entrenador")),
                fechaATexto(doc.get("fechaInicio")), siNo(doc.get("activo")),
                listaATexto(doc.get("maquinas")),
                ejerciciosATexto(doc.get("ejercicios"))
            });
        }
        terminarConsulta(modeloTabla.getRowCount());
    }

    /**
     * Cada entrenador con los clientes que tiene y el plan de cada uno.
     * Une entrenadores + planes + clientes. Si un entrenador no tiene planes, aparece igual
     * con el texto "(sin clientes)".
     */
    // Relaciona entrenadores, planes y clientes para ver quién entrena a quién.
    private void consultarClientesPorEntrenador(Bson filtroEntrenador) {
        prepararColumnas("Entrenador ID", "Entrenador", "Especialidad", "Cliente ID", "Cliente",
                "Plan", "Activo", "Máquinas");
        List<Bson> pasos = Arrays.asList(
                Aggregates.match(filtroEntrenador),
                Aggregates.lookup("plan_entrenamientos", "_id", "entrenadorId", "planes"),
                Aggregates.unwind("$planes", new UnwindOptions().preserveNullAndEmptyArrays(true)),
                Aggregates.lookup("clientes", "planes.clienteId", "_id", "cliente"),
                Aggregates.sort(Sorts.orderBy(Sorts.ascending("_id"), Sorts.ascending("planes._id"))));
        for (Document doc : db().getCollection("entrenadores").aggregate(pasos)) {
            Object plan = doc.get("planes");
            if (plan instanceof Document) {
                Document p = (Document) plan;
                modeloTabla.addRow(new Object[]{
                    doc.get("_id"), doc.get("nombre"), doc.get("especialidad"),
                    p.get("clienteId"), primerNombre(doc.get("cliente")),
                    p.get("nombrePlan"), siNo(p.get("activo")), listaATexto(p.get("maquinas"))
                });
            } else {
                modeloTabla.addRow(new Object[]{
                    doc.get("_id"), doc.get("nombre"), doc.get("especialidad"),
                    "", "(sin clientes)", "", "", ""
                });
            }
        }
        terminarConsulta(modeloTabla.getRowCount());
    }

    /** En cuántos planes aparece cada máquina o herramienta ($unwind separa el arreglo, $group cuenta). */
    // Cuenta cuántos planes usan cada máquina.
    private void resumenUsoDeMaquinas() {
        prepararColumnas("Máquina", "Planes que la usan");
        List<Bson> pasos = Arrays.asList(
                Aggregates.unwind("$maquinas"),
                Aggregates.group("$maquinas", Accumulators.sum("planes", 1)),
                Aggregates.sort(Sorts.orderBy(Sorts.descending("planes"), Sorts.ascending("_id"))));
        for (Document doc : db().getCollection("plan_entrenamientos").aggregate(pasos)) {
            modeloTabla.addRow(new Object[]{texto(doc.get("_id")), doc.get("planes")});
        }
        terminarConsulta(modeloTabla.getRowCount());
    }

    /** Membresías activas agrupadas por tipo: cantidad, total y promedio del precio. */
    // Agrupa las membresías por tipo y calcula el resumen de ingresos.
    private void resumenIngresosPorTipo() {
        prepararColumnas("Tipo", "Cantidad", "Total", "Promedio");
        List<Bson> pasos = Arrays.asList(
                Aggregates.match(Filters.eq("activa", true)),
                Aggregates.group("$tipo",
                        Accumulators.sum("cantidad", 1),
                        Accumulators.sum("total", "$precio"),
                        Accumulators.avg("promedio", "$precio")),
                Aggregates.sort(Sorts.descending("total")));
        int grupos = 0;
        int cantidadTotal = 0;
        double sumaTotal = 0;
        for (Document doc : db().getCollection("membresias").aggregate(pasos)) {
            int cantidad = numero(doc.get("cantidad")).intValue();
            double total = numero(doc.get("total")).doubleValue();
            modeloTabla.addRow(new Object[]{
                texto(doc.get("_id")), cantidad, dos(total), dos(numero(doc.get("promedio")).doubleValue())
            });
            grupos++;
            cantidadTotal += cantidad;
            sumaTotal += total;
        }
        if (grupos > 0) {
            modeloTabla.addRow(new Object[]{"TOTAL", cantidadTotal, dos(sumaTotal), ""});
        }
        terminarConsulta(grupos);
    }

    /** Cuántos planes de entrenamiento tiene cada entrenador. */
    // Agrupa los planes para mostrar cuántos corresponden a cada entrenador.
    private void resumenPlanesPorEntrenador() {
        prepararColumnas("Entrenador ID", "Entrenador", "Planes");
        List<Bson> pasos = Arrays.asList(
                Aggregates.group("$entrenadorId", Accumulators.sum("planes", 1)),
                Aggregates.lookup("entrenadores", "_id", "_id", "entrenador"),
                Aggregates.sort(Sorts.orderBy(Sorts.descending("planes"), Sorts.ascending("_id"))));
        for (Document doc : db().getCollection("plan_entrenamientos").aggregate(pasos)) {
            modeloTabla.addRow(new Object[]{
                doc.get("_id"), primerNombre(doc.get("entrenador")), doc.get("planes")
            });
        }
        terminarConsulta(modeloTabla.getRowCount());
    }

    // ------------------------------------------------------------------
    //  Consultas de la colección maquinas
    // ------------------------------------------------------------------

    /** Máquinas que cumplen un filtro (tipo, estado...). */
    // Busca máquinas aplicando el filtro recibido y muestra el resultado.
    private void consultarMaquinas(Bson filtro) {
        prepararColumnas("ID", "Nombre", "Tipo", "Marca", "Cantidad", "Estado", "Ubicación", "Músculos", "Activa");
        for (Document doc : db().getCollection("maquinas").find(filtro).sort(Sorts.ascending("_id"))) {
            modeloTabla.addRow(new Object[]{
                doc.get("_id"), doc.get("nombre"), doc.get("tipo"), doc.get("marca"),
                doc.get("cantidad"), doc.get("estado"), ubicacionATexto(doc.get("ubicacion")),
                listaATexto(doc.get("musculos")), siNo(doc.get("activa"))
            });
        }
        terminarConsulta(modeloTabla.getRowCount());
    }

    /** Cada máquina con la cantidad de planes que la usan (unión maquinas + plan_entrenamientos por nombre). */
    // Relaciona las máquinas con los planes que las usan.
    private void consultarMaquinasConPlanes() {
        prepararColumnas("ID", "Máquina", "Tipo", "Estado", "Planes que la usan");
        List<Bson> pasos = Arrays.asList(
                Aggregates.lookup("plan_entrenamientos", "nombre", "maquinas", "planes"),
                Aggregates.sort(Sorts.ascending("_id")));
        for (Document doc : db().getCollection("maquinas").aggregate(pasos)) {
            Object planes = doc.get("planes");
            modeloTabla.addRow(new Object[]{
                doc.get("_id"), doc.get("nombre"), doc.get("tipo"), doc.get("estado"),
                planes instanceof List ? ((List<?>) planes).size() : 0
            });
        }
        terminarConsulta(modeloTabla.getRowCount());
    }

    /** Máquinas agrupadas por tipo: cuántos modelos y cuántas unidades en total. */
    // Agrupa las máquinas por tipo y suma sus unidades.
    private void resumenMaquinasPorTipo() {
        prepararColumnas("Tipo", "Máquinas distintas", "Unidades en total");
        List<Bson> pasos = Arrays.asList(
                Aggregates.group("$tipo",
                        Accumulators.sum("modelos", 1),
                        Accumulators.sum("unidades", "$cantidad")),
                Aggregates.sort(Sorts.descending("unidades")));
        int grupos = 0;
        int modelosTotal = 0;
        int unidadesTotal = 0;
        for (Document doc : db().getCollection("maquinas").aggregate(pasos)) {
            int modelos = numero(doc.get("modelos")).intValue();
            int unidades = numero(doc.get("unidades")).intValue();
            modeloTabla.addRow(new Object[]{texto(doc.get("_id")), modelos, unidades});
            grupos++;
            modelosTotal += modelos;
            unidadesTotal += unidades;
        }
        if (grupos > 0) {
            modeloTabla.addRow(new Object[]{"TOTAL", modelosTotal, unidadesTotal});
        }
        terminarConsulta(grupos);
    }

    /** Convierte la ubicación { zona, piso } en texto: "Sala de pesas (piso 1)". */
    private String ubicacionATexto(Object valor) {
        if (!(valor instanceof Document)) return texto(valor);
        Document u = (Document) valor;
        return texto(u.get("zona")) + " (piso " + texto(u.get("piso")) + ")";
    }

    // ------------------------------------------------------------------
    //  Utilidades
    // ------------------------------------------------------------------

    // Facilita el acceso a la base de datos desde esta ventana.
    private MongoDatabase db() {
        return ConexionMongoDB.obtenerConexion();
    }

    /** Vacía la tabla y le pone los nombres de columna de la consulta actual. */
    private void prepararColumnas(String... columnas) {
        modeloTabla.setRowCount(0);
        modeloTabla.setColumnIdentifiers(columnas);
    }

    private void terminarConsulta(int cantidad) {
        lblResultados.setText(cantidad == 0
                ? "No se encontraron resultados."
                : "Resultados encontrados: " + cantidad);
        ajustarColumnas();
    }

    /** Da a cada columna el ancho que necesita su contenido; si no caben, aparece la barra horizontal. */
    private void ajustarColumnas() {
        javax.swing.table.TableColumnModel columnas = tblResultados.getColumnModel();
        int total = 0;
        for (int c = 0; c < columnas.getColumnCount(); c++) {
            java.awt.Component cabecera = tblResultados.getTableHeader().getDefaultRenderer()
                    .getTableCellRendererComponent(tblResultados, columnas.getColumn(c).getHeaderValue(), false, false, 0, c);
            int ancho = cabecera.getPreferredSize().width;
            for (int f = 0; f < tblResultados.getRowCount(); f++) {
                java.awt.Component celda = tblResultados.prepareRenderer(tblResultados.getCellRenderer(f, c), f, c);
                ancho = Math.max(ancho, celda.getPreferredSize().width);
            }
            ancho = Math.min(ancho + 16, 320);
            columnas.getColumn(c).setPreferredWidth(ancho);
            total += ancho;
        }
        boolean caben = total <= jScrollPane1.getViewport().getWidth();
        tblResultados.setAutoResizeMode(caben ? JTable.AUTO_RESIZE_ALL_COLUMNS : JTable.AUTO_RESIZE_OFF);
    }

    /** Patrón "contiene este texto", sin importar mayúsculas ni minúsculas. */
    private Pattern contiene(String texto) {
        return Pattern.compile(Pattern.quote(texto), Pattern.CASE_INSENSITIVE);
    }

    private int leerEntero(String texto, String campo) {
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El campo \"" + campo + "\" debe ser un número entero.");
        }
    }

    private double leerNumero(String texto, String campo) {
        try {
            double n = Double.parseDouble(texto.replace(',', '.'));
            if (Double.isNaN(n) || Double.isInfinite(n)) throw new NumberFormatException();
            return n;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El campo \"" + campo + "\" debe ser un número.");
        }
    }

    private String quitarDosPuntos(String etiqueta) {
        return etiqueta.replace(":", "").trim();
    }

    private String texto(Object valor) {
        return valor == null ? "" : valor.toString();
    }

    private String siNo(Object valor) {
        return Boolean.TRUE.equals(valor) ? "Sí" : "No";
    }

    private Number numero(Object valor) {
        return valor instanceof Number ? (Number) valor : Integer.valueOf(0);
    }

    private String dos(double valor) {
        return String.format(Locale.US, "%.2f", valor);
    }

    /** Convierte un arreglo de MongoDB (["a", "b"]) en texto "a, b". */
    private String listaATexto(Object valor) {
        if (!(valor instanceof Iterable)) return texto(valor);
        List<String> partes = new ArrayList<>();
        for (Object o : (Iterable<?>) valor) partes.add(String.valueOf(o));
        return String.join(", ", partes);
    }

    /** Convierte un objeto embebido { a: "08:00", b: "16:00" } en texto "08:00-16:00". */
    private String rangoATexto(Object valor, String claveA, String claveB) {
        if (valor instanceof Document) {
            Document d = (Document) valor;
            return texto(d.get(claveA)) + "-" + texto(d.get(claveB));
        }
        return texto(valor);
    }

    /** Fecha guardada en MongoDB (UTC) a texto AAAA-MM-DD. */
    private String fechaATexto(Object valor) {
        if (valor instanceof Date) {
            return ((Date) valor).toInstant().atZone(ZoneOffset.UTC).toLocalDate().toString();
        }
        return texto(valor);
    }

    private String ejerciciosATexto(Object valor) {
        if (!(valor instanceof Iterable)) return texto(valor);
        List<String> partes = new ArrayList<>();
        for (Object o : (Iterable<?>) valor) {
            if (o instanceof Document) {
                Document ej = (Document) o;
                StringBuilder sb = new StringBuilder(texto(ej.get("nombre")));
                sb.append(" ").append(texto(ej.get("series"))).append("x").append(texto(ej.get("repeticiones")));
                Object peso = ej.get("peso");
                if (peso instanceof Number && ((Number) peso).doubleValue() > 0) {
                    sb.append(" ").append(peso).append("kg");
                }
                partes.add(sb.toString());
            } else {
                partes.add(String.valueOf(o));
            }
        }
        return String.join("; ", partes);
    }

    /** Resultado de un $lookup: toma el nombre del primer documento unido. */
    private String primerNombre(Object listaUnida) {
        if (listaUnida instanceof List && !((List<?>) listaUnida).isEmpty()) {
            Object primero = ((List<?>) listaUnida).get(0);
            if (primero instanceof Document) return texto(((Document) primero).get("nombre"));
        }
        return "(no existe)";
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        panelConsulta = new javax.swing.JPanel();
        lblConsulta = new javax.swing.JLabel();
        lblParam1 = new javax.swing.JLabel();
        lblParam2 = new javax.swing.JLabel();
        lblAyuda = new javax.swing.JLabel();
        cmbConsulta = new javax.swing.JComboBox<>();
        tfParam1 = new javax.swing.JTextField();
        tfParam2 = new javax.swing.JTextField();
        panelTabla = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblResultados = new javax.swing.JTable();
        lblResultados = new javax.swing.JLabel();
        jPanel1 = new javax.swing.JPanel();
        btnConsultar = new javax.swing.JButton();
        btnLimpiar = new javax.swing.JButton();
        btnVolver = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Consultas");
        setPreferredSize(new java.awt.Dimension(800, 600));
        setResizable(false);

        panelConsulta.setBackground(new java.awt.Color(255, 255, 255));
        panelConsulta.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        lblConsulta.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblConsulta.setText("Consulta : ");

        lblParam1.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblParam1.setText("Valor : ");

        lblParam2.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblParam2.setText("Hasta : ");

        lblAyuda.setFont(new java.awt.Font("Segoe UI", 2, 12)); // NOI18N
        lblAyuda.setForeground(new java.awt.Color(113, 128, 150));
        lblAyuda.setText("Elige una consulta de la lista.");

        cmbConsulta.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cmbConsulta.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Clientes: activos", "Clientes: buscar por nombre", "Clientes: por rango de edad", "Clientes: por objetivo", "Entrenadores: por especialidad", "Entrenadores: experiencia mínima", "Membresías: por tipo", "Membresías: activas con precio mayor a", "Membresías: con nombre del cliente", "Planes: de un cliente", "Planes: de un entrenador", "Resumen: ingresos por tipo de membresía", "Resumen: planes por entrenador", "Entrenadores: clientes y plan de todos ", "Entrenador: clientes y plan (por nombre) ", "Planes: por máquina o herramienta", "Resumen: uso de máquinas en los planes", "Máquinas: por tipo", "Máquinas: por estado", "Máquinas: con cantidad de planes que las usan", "Resumen: máquinas por tipo" }));
        cmbConsulta.addActionListener(this::cmbConsultaActionPerformed);

        tfParam1.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfParam1.setForeground(new java.awt.Color(27, 43, 75));
        tfParam1.addActionListener(this::tfParam1ActionPerformed);

        tfParam2.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfParam2.setForeground(new java.awt.Color(27, 43, 75));
        tfParam2.addActionListener(this::tfParam2ActionPerformed);

        javax.swing.GroupLayout panelConsultaLayout = new javax.swing.GroupLayout(panelConsulta);
        panelConsulta.setLayout(panelConsultaLayout);
        panelConsultaLayout.setHorizontalGroup(
            panelConsultaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelConsultaLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(panelConsultaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblAyuda, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(panelConsultaLayout.createSequentialGroup()
                        .addComponent(lblParam1, javax.swing.GroupLayout.PREFERRED_SIZE, 135, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(tfParam1, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(30, 30, 30)
                        .addComponent(lblParam2, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(tfParam2, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(panelConsultaLayout.createSequentialGroup()
                        .addComponent(lblConsulta, javax.swing.GroupLayout.PREFERRED_SIZE, 135, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cmbConsulta, javax.swing.GroupLayout.PREFERRED_SIZE, 380, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap())
        );
        panelConsultaLayout.setVerticalGroup(
            panelConsultaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelConsultaLayout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(panelConsultaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblConsulta)
                    .addComponent(cmbConsulta, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(panelConsultaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblParam1)
                    .addComponent(tfParam1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblParam2)
                    .addComponent(tfParam2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblAyuda)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        panelTabla.setBackground(new java.awt.Color(255, 255, 255));
        panelTabla.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        tblResultados.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "ID", "Nombre", "Dato 1", "Dato 2", "Dato 3"
            }
        ));
        jScrollPane1.setViewportView(tblResultados);

        lblResultados.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblResultados.setForeground(new java.awt.Color(27, 43, 75));
        lblResultados.setText("Elige una consulta y pulsa Consultar.");

        javax.swing.GroupLayout panelTablaLayout = new javax.swing.GroupLayout(panelTabla);
        panelTabla.setLayout(panelTablaLayout);
        panelTablaLayout.setHorizontalGroup(
            panelTablaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelTablaLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(panelTablaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 756, Short.MAX_VALUE)
                    .addComponent(lblResultados))
                .addContainerGap())
        );
        panelTablaLayout.setVerticalGroup(
            panelTablaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelTablaLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 280, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblResultados)
                .addContainerGap())
        );

        jPanel1.setBackground(new java.awt.Color(153, 153, 153));
        jPanel1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        btnConsultar.setBackground(new java.awt.Color(22, 166, 161));
        btnConsultar.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnConsultar.setForeground(new java.awt.Color(255, 255, 255));
        btnConsultar.setText("Consultar");
        btnConsultar.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));

        btnLimpiar.setBackground(new java.awt.Color(113, 128, 150));
        btnLimpiar.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnLimpiar.setForeground(new java.awt.Color(255, 255, 255));
        btnLimpiar.setText("Limpiar");
        btnLimpiar.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));

        btnVolver.setBackground(new java.awt.Color(11, 45, 82));
        btnVolver.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnVolver.setForeground(new java.awt.Color(255, 255, 255));
        btnVolver.setText("Volver");
        btnVolver.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(55, 55, 55)
                .addComponent(btnConsultar, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(51, 51, 51)
                .addComponent(btnLimpiar, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(51, 51, 51)
                .addComponent(btnVolver, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnConsultar)
                    .addComponent(btnLimpiar)
                    .addComponent(btnVolver))
                .addContainerGap(17, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(panelConsulta, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(panelTabla, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(panelConsulta, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(panelTabla, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void tfParam2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_tfParam2ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_tfParam2ActionPerformed

    private void tfParam1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_tfParam1ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_tfParam1ActionPerformed

    private void cmbConsultaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cmbConsultaActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_cmbConsultaActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new MenuConsultas().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnConsultar;
    private javax.swing.JButton btnLimpiar;
    private javax.swing.JButton btnVolver;
    private javax.swing.JComboBox<String> cmbConsulta;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblAyuda;
    private javax.swing.JLabel lblConsulta;
    private javax.swing.JLabel lblParam1;
    private javax.swing.JLabel lblParam2;
    private javax.swing.JLabel lblResultados;
    private javax.swing.JPanel panelConsulta;
    private javax.swing.JPanel panelTabla;
    private javax.swing.JTable tblResultados;
    private javax.swing.JTextField tfParam1;
    private javax.swing.JTextField tfParam2;
    // End of variables declaration//GEN-END:variables
}
