/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package javaapplication29;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import org.bson.Document;
/**
 * Pantalla para administrar las máquinas del gimnasio (CRUD de la colección "maquinas").
 *
 * Cada máquina guarda: nombre, tipo, marca, cantidad de unidades, estado, ubicación
 * (zona y piso, como objeto anidado), músculos que trabaja (lista) y si está activa.
 *
 * Los planes de entrenamiento guardan los NOMBRES de las máquinas (campo "maquinas"),
 * por eso aquí no se puede borrar ni renombrar una máquina que algún plan esté usando.
 */

public class MenuMaquinas extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(MenuMaquinas.class.getName());

    private MongoCollection<Document> coleccion;
    private DefaultTableModel modeloTabla;
    private Integer idSeleccionado = null;
    private String nombreSeleccionado = null; // nombre que tenía la máquina al seleccionarla

    public MenuMaquinas() {
        initComponents();
        setLocationRelativeTo(null);

        modeloTabla = (DefaultTableModel) tblMaquinas.getModel();
        modeloTabla.setColumnIdentifiers(new Object[]{
            "ID", "Nombre", "Tipo", "Marca", "Cantidad", "Estado", "Ubicación", "Músculos", "Activa"});
        modeloTabla.setRowCount(0);
        tblMaquinas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblMaquinas.setRowHeight(24);

        // Tabla con barras de desplazamiento y columnas con ancho propio (no apretadas)
        tblMaquinas.setAutoResizeMode(javax.swing.JTable.AUTO_RESIZE_OFF);
        int[] anchos = {40, 160, 90, 100, 70, 130, 140, 200, 60};
        for (int i = 0; i < anchos.length; i++) {
            tblMaquinas.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        tblMaquinas.getTableHeader().setFont(new java.awt.Font("Segoe UI", 1, 13));
        tblMaquinas.setGridColor(new java.awt.Color(220, 220, 220));
        jScrollPane1.setVerticalScrollBarPolicy(javax.swing.ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        jScrollPane1.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        tblMaquinas.setDefaultEditor(Object.class, null); // las celdas solo se leen

        configurarEventos();
        limpiarCampos();

        // Al cerrar esta ventana, vuelve a mostrarse el menú principal
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent e) {
                for (java.awt.Frame f : java.awt.Frame.getFrames()) {
                    if (f instanceof MenuPrincipal) f.setVisible(true);
                }
            }
        });

        try {
            coleccion = ConexionMongoDB.obtenerConexion().getCollection("maquinas");
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo conectar con MongoDB.\nVerifica que MongoDB esté iniciado.\n\nDetalle: " + e.getMessage());
        }
    }

    // Asigna a cada botón la acción correspondiente.
    private void configurarEventos() {
        jButton1.addActionListener(e -> guardarMaquina());
        jButton2.addActionListener(e -> actualizarMaquina());
        jButton3.addActionListener(e -> eliminarMaquina());
        jButton4.addActionListener(e -> limpiarCampos());

        tblMaquinas.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                llenarCamposDesdeTabla();
            }
        });
    }

    /** Lee las máquinas de MongoDB y las muestra en la tabla. */
    // Obtiene las máquinas almacenadas y las presenta en la tabla.
    private void cargarTabla() {
        if (coleccion == null) return;
        try {
            modeloTabla.setRowCount(0);
            for (Document doc : coleccion.find().sort(Sorts.ascending("_id"))) {
                Document ubicacion = doc.get("ubicacion", Document.class);
                String textoUbicacion = ubicacion == null ? "" :
                        ubicacion.getString("zona") + " (piso " + ubicacion.get("piso") + ")";
                List<?> musculos = doc.getList("musculos", Object.class);
                String textoMusculos = musculos == null ? "" : String.join(", ",
                        musculos.stream().map(String::valueOf).toArray(String[]::new));
                modeloTabla.addRow(new Object[]{
                    doc.get("_id"), doc.get("nombre"), doc.get("tipo"), doc.get("marca"),
                    doc.get("cantidad"), doc.get("estado"), textoUbicacion, textoMusculos,
                    Boolean.TRUE.equals(doc.getBoolean("activa")) ? "Sí" : "No"
                });
            }
        } catch (Exception e) {
            mostrarError("No se pudieron cargar las máquinas:\n" + e.getMessage());
        }
    }

    // Guarda una máquina nueva si la información ingresada es válida.
    private void guardarMaquina() {
        if (coleccion == null) return;
        if (!camposValidos(false)) return;
        try {
            int nuevoId = siguienteId();
            coleccion.insertOne(crearDocumentoDesdeCampos(nuevoId));
            JOptionPane.showMessageDialog(this, "Máquina guardada correctamente. ID: " + nuevoId,
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo guardar la máquina:\n" + e.getMessage());
        }
    }

    // Actualiza los datos de la máquina seleccionada.
    private void actualizarMaquina() {
        if (coleccion == null) return;
        if (idSeleccionado == null) {
            mostrarError("Selecciona una máquina de la tabla antes de actualizar.");
            return;
        }
        if (!camposValidos(true)) return;
        try {
            Document datos = crearDocumentoDesdeCampos(idSeleccionado);
            // Los planes guardan el nombre de la máquina: si el nombre cambia, avisar antes de romper esa relación.
            if (!datos.getString("nombre").equals(nombreSeleccionado) && !puedeCambiarNombre()) return;
            UpdateResult resultado = coleccion.updateOne(Filters.eq("_id", idSeleccionado),
                    Updates.combine(
                            Updates.set("nombre", datos.get("nombre")),
                            Updates.set("tipo", datos.get("tipo")),
                            Updates.set("marca", datos.get("marca")),
                            Updates.set("cantidad", datos.get("cantidad")),
                            Updates.set("estado", datos.get("estado")),
                            Updates.set("ubicacion", datos.get("ubicacion")),
                            Updates.set("musculos", datos.get("musculos")),
                            Updates.set("activa", datos.get("activa"))));
            if (resultado.getMatchedCount() == 0) {
                mostrarError("No existe la máquina seleccionada.");
                return;
            }
            JOptionPane.showMessageDialog(this, "Máquina actualizada correctamente.",
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo actualizar la máquina:\n" + e.getMessage());
        }
    }

    // Borra de MongoDB la máquina que se haya seleccionado.
    private void eliminarMaquina() {
        if (coleccion == null) return;
        if (idSeleccionado == null) {
            mostrarError("Selecciona una máquina de la tabla antes de eliminar.");
            return;
        }
        if (!puedeEliminar()) return;
        int confirmacion = JOptionPane.showConfirmDialog(this,
                "¿Seguro que deseas eliminar la máquina con ID " + idSeleccionado + "?",
                "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmacion != JOptionPane.YES_OPTION) return;
        try {
            DeleteResult resultado = coleccion.deleteOne(Filters.eq("_id", idSeleccionado));
            if (resultado.getDeletedCount() == 0) {
                mostrarError("No se encontró la máquina para eliminar.");
                return;
            }
            JOptionPane.showMessageDialog(this, "Máquina eliminada correctamente.",
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo eliminar la máquina:\n" + e.getMessage());
        }
    }

    // Cuenta los planes de entrenamiento que usan la máquina (por su nombre).
    private long planesQueUsan(String nombreMaquina) {
        return ConexionMongoDB.obtenerConexion().getCollection("plan_entrenamientos")
                .countDocuments(Filters.eq("maquinas", nombreMaquina));
    }

    // Revisa que ningún plan use la máquina; si alguno la usa, avisa y no se puede borrar.
    private boolean puedeEliminar() {
        try {
            long planes = planesQueUsan(nombreSeleccionado);
            if (planes > 0) {
                mostrarError("No se puede eliminar esta máquina porque la usan "
                        + planes + " plan(es) de entrenamiento.\n"
                        + "Quítala de esos planes y vuelve a intentarlo.\n"
                        + "(Si solo no se usa más, puedes desmarcar \"Activa\".)");
                return false;
            }
        } catch (Exception e) {
            mostrarError("No se pudo verificar si la máquina está en planes:\n" + e.getMessage());
            return false;
        }
        return true;
    }

    // Revisa que se pueda cambiar el nombre: ningún plan debe estar usando el nombre anterior.
    private boolean puedeCambiarNombre() {
        try {
            long planes = planesQueUsan(nombreSeleccionado);
            if (planes > 0) {
                mostrarError("No se puede cambiar el nombre de \"" + nombreSeleccionado + "\" porque la usan "
                        + planes + " plan(es) de entrenamiento.\n"
                        + "Cambia el nombre en esos planes o deja el nombre como está.");
                return false;
            }
        } catch (Exception e) {
            mostrarError("No se pudo verificar si la máquina está en planes:\n" + e.getMessage());
            return false;
        }
        return true;
    }

    /** Siguiente _id disponible: el mayor existente + 1. */
    private int siguienteId() {
        Document ultimo = coleccion.find().sort(Sorts.descending("_id")).first();
        if (ultimo == null || !(ultimo.get("_id") instanceof Number)) return 1;
        return ((Number) ultimo.get("_id")).intValue() + 1;
    }

    /** Arma el documento de MongoDB con lo que hay escrito en los campos. */
    // Construye el documento con los datos que se escribirán en MongoDB.
    private Document crearDocumentoDesdeCampos(int id) {
        List<String> musculos = new ArrayList<>();
        for (String parte : tfMusculos.getText().split(",")) {
            if (!parte.trim().isEmpty()) musculos.add(parte.trim());
        }
        Document ubicacion = new Document("zona", tfZona.getText().trim())
                .append("piso", Integer.parseInt(tfPiso.getText().trim()));
        return new Document("_id", id)
                .append("nombre", tfNombreMaquina.getText().trim())
                .append("tipo", cmbTipo.getSelectedItem().toString())
                .append("marca", tfMarca.getText().trim())
                .append("cantidad", Integer.parseInt(tfCantidad.getText().trim()))
                .append("estado", cmbEstado.getSelectedItem().toString())
                .append("ubicacion", ubicacion)
                .append("musculos", musculos)
                .append("activa", chkActiva.isSelected());
    }

    // Comprueba que los datos necesarios estén completos y tengan el formato esperado.
    private boolean camposValidos(boolean paraActualizar) {
        if (paraActualizar && idSeleccionado == null) {
            mostrarError("Selecciona una máquina de la tabla.");
            return false;
        }
        if (tfNombreMaquina.getText().trim().isEmpty()
                || tfMarca.getText().trim().isEmpty()
                || tfCantidad.getText().trim().isEmpty()
                || tfZona.getText().trim().isEmpty()
                || tfPiso.getText().trim().isEmpty()) {
            mostrarError("Nombre, marca, cantidad, zona y piso son obligatorios.");
            return false;
        }
        if (cmbTipo.getSelectedIndex() < 0 || cmbEstado.getSelectedIndex() < 0) {
            mostrarError("Elige el tipo y el estado de la máquina.");
            return false;
        }
        try {
            int cantidad = Integer.parseInt(tfCantidad.getText().trim());
            if (cantidad < 1) {
                mostrarError("La cantidad debe ser al menos 1.");
                return false;
            }
            if (cantidad > 100) {
                mostrarError("La cantidad no puede ser mayor que 100.");
                return false;
            }
        } catch (NumberFormatException e) {
            mostrarError("La cantidad debe ser un número entero.");
            return false;
        }
        try {
            int piso = Integer.parseInt(tfPiso.getText().trim());
            if (piso < 0 || piso > 20) {
                mostrarError("El piso debe estar entre 0 y 20.");
                return false;
            }
        } catch (NumberFormatException e) {
            mostrarError("El piso debe ser un número entero.");
            return false;
        }
        // Dos máquinas no pueden llamarse igual (los planes las identifican por nombre).
        Document repetida = coleccion.find(Filters.regex("nombre",
                java.util.regex.Pattern.compile("^" + java.util.regex.Pattern.quote(tfNombreMaquina.getText().trim()) + "$",
                        java.util.regex.Pattern.CASE_INSENSITIVE))).first();
        if (repetida != null && !(paraActualizar && idSeleccionado.equals(((Number) repetida.get("_id")).intValue()))) {
            mostrarError("Ya existe una máquina con ese nombre (ID " + repetida.get("_id") + ").");
            return false;
        }
        return true;
    }

    private void llenarCamposDesdeTabla() {
        int filaVista = tblMaquinas.getSelectedRow();
        if (filaVista < 0) return;
        int fila = tblMaquinas.convertRowIndexToModel(filaVista);
        idSeleccionado = Integer.valueOf(modeloTabla.getValueAt(fila, 0).toString());
        nombreSeleccionado = textoCelda(fila, 1);
        tfNombreMaquina.setText(nombreSeleccionado);
        cmbTipo.setSelectedItem(textoCelda(fila, 2));
        tfMarca.setText(textoCelda(fila, 3));
        tfCantidad.setText(textoCelda(fila, 4));
        cmbEstado.setSelectedItem(textoCelda(fila, 5));
        // La ubicación se muestra como "Zona (piso N)": se separa de nuevo en dos campos.
        String ubicacion = textoCelda(fila, 6);
        int p = ubicacion.lastIndexOf(" (piso ");
        if (p >= 0) {
            tfZona.setText(ubicacion.substring(0, p));
            tfPiso.setText(ubicacion.substring(p + 7, ubicacion.length() - 1));
        } else {
            tfZona.setText(ubicacion);
            tfPiso.setText("");
        }
        tfMusculos.setText(textoCelda(fila, 7));
        chkActiva.setSelected("Sí".equals(textoCelda(fila, 8)));
    }

    private String textoCelda(int fila, int columna) {
        Object valor = modeloTabla.getValueAt(fila, columna);
        return valor == null ? "" : valor.toString();
    }

    private void limpiarCampos() {
        idSeleccionado = null;
        nombreSeleccionado = null;
        tfNombreMaquina.setText("");
        cmbTipo.setSelectedIndex(0);
        tfMarca.setText("");
        tfCantidad.setText("");
        cmbEstado.setSelectedIndex(0);
        tfZona.setText("");
        tfPiso.setText("");
        tfMusculos.setText("");
        chkActiva.setSelected(true);
        tblMaquinas.clearSelection();
        tfNombreMaquina.requestFocusInWindow();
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

        panelTabla = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblMaquinas = new javax.swing.JTable();
        panelCampos = new javax.swing.JPanel();
        lblNombre = new javax.swing.JLabel();
        lblCantidad = new javax.swing.JLabel();
        lblTipo = new javax.swing.JLabel();
        lblEstado = new javax.swing.JLabel();
        lblMarca = new javax.swing.JLabel();
        lblZona = new javax.swing.JLabel();
        lblMusculos = new javax.swing.JLabel();
        lblPiso = new javax.swing.JLabel();
        lblActiva = new javax.swing.JLabel();
        tfNombreMaquina = new javax.swing.JTextField();
        tfCantidad = new javax.swing.JTextField();
        cmbTipo = new javax.swing.JComboBox<>();
        cmbEstado = new javax.swing.JComboBox<>();
        tfMarca = new javax.swing.JTextField();
        tfZona = new javax.swing.JTextField();
        tfMusculos = new javax.swing.JTextField();
        tfPiso = new javax.swing.JTextField();
        chkActiva = new javax.swing.JCheckBox();
        jPanel1 = new javax.swing.JPanel();
        jButton1 = new javax.swing.JButton();
        jButton2 = new javax.swing.JButton();
        jButton3 = new javax.swing.JButton();
        jButton4 = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setResizable(false);

        panelTabla.setBackground(new java.awt.Color(255, 255, 255));
        panelTabla.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        tblMaquinas.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null}
            },
            new String [] {
                "ID", "Nombre", "Tipo", "Marca", "Cantidad", "Estado", "Ubicación", "Músculos", "Activa"
            }
        ));
        jScrollPane1.setViewportView(tblMaquinas);

        javax.swing.GroupLayout panelTablaLayout = new javax.swing.GroupLayout(panelTabla);
        panelTabla.setLayout(panelTablaLayout);
        panelTablaLayout.setHorizontalGroup(
            panelTablaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelTablaLayout.createSequentialGroup()
                .addGap(10, 10, 10)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 760, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        panelTablaLayout.setVerticalGroup(
            panelTablaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelTablaLayout.createSequentialGroup()
                .addGap(10, 10, 10)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 233, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(7, Short.MAX_VALUE))
        );

        panelCampos.setBackground(new java.awt.Color(255, 255, 255));
        panelCampos.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        lblNombre.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblNombre.setText("Nombre : ");

        lblCantidad.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblCantidad.setText("Cantidad : ");

        lblTipo.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblTipo.setText("Tipo :");

        lblEstado.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblEstado.setText("Estado :");

        lblMarca.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblMarca.setText("Marca :");

        lblZona.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblZona.setText("Zona :");

        lblMusculos.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblMusculos.setText("Músculos :");

        lblPiso.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblPiso.setText("Piso :");

        lblActiva.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblActiva.setText("Activa :");

        tfNombreMaquina.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfNombreMaquina.setForeground(new java.awt.Color(27, 43, 75));

        tfCantidad.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfCantidad.setForeground(new java.awt.Color(27, 43, 75));

        cmbTipo.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cmbTipo.setForeground(new java.awt.Color(27, 43, 75));
        cmbTipo.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Cardio", "Fuerza", "Peso libre", "Funcional", "Accesorio" }));

        cmbEstado.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cmbEstado.setForeground(new java.awt.Color(27, 43, 75));
        cmbEstado.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Operativa", "En mantenimiento", "Fuera de servicio" }));

        tfMarca.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfMarca.setForeground(new java.awt.Color(27, 43, 75));

        tfZona.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfZona.setForeground(new java.awt.Color(27, 43, 75));

        tfMusculos.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfMusculos.setForeground(new java.awt.Color(27, 43, 75));

        tfPiso.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfPiso.setForeground(new java.awt.Color(27, 43, 75));

        chkActiva.setSelected(true);
        chkActiva.setText("Activa");

        javax.swing.GroupLayout panelCamposLayout = new javax.swing.GroupLayout(panelCampos);
        panelCampos.setLayout(panelCamposLayout);
        panelCamposLayout.setHorizontalGroup(
            panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelCamposLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblNombre)
                    .addComponent(lblTipo)
                    .addComponent(lblMarca)
                    .addComponent(lblMusculos)
                    .addComponent(lblActiva))
                .addGap(6, 6, 6)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(tfNombreMaquina)
                    .addComponent(cmbTipo, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(tfMarca)
                    .addComponent(tfMusculos)
                    .addComponent(chkActiva))
                .addGap(24, 24, 24)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblCantidad)
                    .addComponent(lblEstado)
                    .addComponent(lblZona)
                    .addComponent(lblPiso))
                .addGap(6, 6, 6)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(tfCantidad)
                    .addComponent(cmbEstado, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(tfZona)
                    .addComponent(tfPiso))
                .addGap(12, 12, 12))
        );
        panelCamposLayout.setVerticalGroup(
            panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelCamposLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblNombre)
                    .addComponent(tfNombreMaquina, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblCantidad)
                    .addComponent(tfCantidad, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblTipo)
                    .addComponent(cmbTipo, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblEstado)
                    .addComponent(cmbEstado, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblMarca)
                    .addComponent(tfMarca, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblZona)
                    .addComponent(tfZona, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblMusculos)
                    .addComponent(tfMusculos, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPiso)
                    .addComponent(tfPiso, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblActiva)
                    .addComponent(chkActiva))
                .addGap(12, 12, 12))
        );

        jPanel1.setBackground(new java.awt.Color(153, 153, 153));
        jPanel1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        jButton1.setBackground(new java.awt.Color(22, 166, 161));
        jButton1.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jButton1.setForeground(new java.awt.Color(255, 255, 255));
        jButton1.setText("Guardar");
        jButton1.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));

        jButton2.setBackground(new java.awt.Color(11, 45, 82));
        jButton2.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jButton2.setForeground(new java.awt.Color(255, 255, 255));
        jButton2.setText("Actualizar");
        jButton2.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));

        jButton3.setBackground(new java.awt.Color(231, 76, 60));
        jButton3.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jButton3.setForeground(new java.awt.Color(255, 255, 255));
        jButton3.setText("Eliminar");
        jButton3.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));

        jButton4.setBackground(new java.awt.Color(113, 128, 150));
        jButton4.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jButton4.setForeground(new java.awt.Color(255, 255, 255));
        jButton4.setText("Limpiar");
        jButton4.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(55, 55, 55)
                .addComponent(jButton1, javax.swing.GroupLayout.PREFERRED_SIZE, 82, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(51, 51, 51)
                .addComponent(jButton2)
                .addGap(51, 51, 51)
                .addComponent(jButton3, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(51, 51, 51)
                .addComponent(jButton4, javax.swing.GroupLayout.PREFERRED_SIZE, 80, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jButton3)
                    .addComponent(jButton4)
                    .addComponent(jButton2)
                    .addComponent(jButton1))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(panelCampos, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(panelTabla, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(panelCampos, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(panelTabla, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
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
        java.awt.EventQueue.invokeLater(() -> new MenuMaquinas().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JCheckBox chkActiva;
    private javax.swing.JComboBox<String> cmbEstado;
    private javax.swing.JComboBox<String> cmbTipo;
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JButton jButton3;
    private javax.swing.JButton jButton4;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblActiva;
    private javax.swing.JLabel lblCantidad;
    private javax.swing.JLabel lblEstado;
    private javax.swing.JLabel lblMarca;
    private javax.swing.JLabel lblMusculos;
    private javax.swing.JLabel lblNombre;
    private javax.swing.JLabel lblPiso;
    private javax.swing.JLabel lblTipo;
    private javax.swing.JLabel lblZona;
    private javax.swing.JPanel panelCampos;
    private javax.swing.JPanel panelTabla;
    private javax.swing.JTable tblMaquinas;
    private javax.swing.JTextField tfCantidad;
    private javax.swing.JTextField tfMarca;
    private javax.swing.JTextField tfMusculos;
    private javax.swing.JTextField tfNombreMaquina;
    private javax.swing.JTextField tfPiso;
    private javax.swing.JTextField tfZona;
    // End of variables declaration//GEN-END:variables
}
