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
 *
 * @author 001ky
 */
public class MenuMembresias extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(MenuMembresias.class.getName());

    private MongoCollection<Document> coleccion;
    private DefaultTableModel modeloTabla;
    private Integer idSeleccionado = null;

    /*
     * Catálogo de tipos de membresía. Los cuatro arreglos van en el mismo orden:
     * la posición 0 es Básica, la 1 es Premium, y así sucesivamente.
     * Al elegir un tipo en el ComboBox, el precio, la duración y el horario
     * se llenan solos con los valores de esta lista.
     */
    private static final String[] TIPOS = {"Básica", "Premium", "Anual", "Estudiante", "Familiar"};
    private static final int[] PRECIOS = {20, 45, 150, 15, 80};
    private static final int[] DURACIONES = {1, 3, 12, 1, 3};
    private static final String[] HORARIOS = {"06:00-12:00", "06:00-22:00", "05:00-23:00", "08:00-20:00", "06:00-21:00"};

    /*
     * Campos de la pantalla:
     *   cmbCliente   = Cliente (lista con "ID - Nombre")
     *   cmbTipo      = Tipo (lista con los tipos de arriba)
     *   tfPrecio     = Precio (solo lectura, lo pone el tipo)
     *   tfDuracion   = Duración en meses (solo lectura, lo pone el tipo)
     *   tfHorario    = Horario (solo lectura, lo pone el tipo)
     *   tfBeneficios = Beneficios (separados por comas)
     *   chkActivo    = Activa
     */
    public MenuMembresias() {
        initComponents();
        setLocationRelativeTo(null);

        // Las membresías no tienen "objetivos": se oculta ese campo del diseño.
        lblObjetivos.setVisible(false);
        tfObjetivos.setVisible(false);

        modeloTabla = (DefaultTableModel) tblMembresias.getModel();
        modeloTabla.setColumnIdentifiers(new Object[]{
            "ID", "Cliente ID", "Tipo", "Precio", "Duración (meses)", "Beneficios", "Horario", "Activa"});
        modeloTabla.setRowCount(0);
        tblMembresias.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblMembresias.setRowHeight(24);

        // Tabla con barras de desplazamiento y columnas con ancho propio (no apretadas)
        tblMembresias.setAutoResizeMode(javax.swing.JTable.AUTO_RESIZE_OFF);
        int[] anchos = {50, 90, 110, 80, 130, 180, 110, 70};
        for (int i = 0; i < anchos.length; i++) {
            tblMembresias.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        tblMembresias.getTableHeader().setFont(new java.awt.Font("Segoe UI", 1, 13));
        tblMembresias.setGridColor(new java.awt.Color(220, 220, 220));
        jScrollPane1.setVerticalScrollBarPolicy(javax.swing.ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        jScrollPane1.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        tblMembresias.setDefaultEditor(Object.class, null); // las celdas solo se leen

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
            coleccion = ConexionMongoDB.obtenerConexion().getCollection("membresias");
            ListasCombo.cargarClientes(cmbCliente);
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo conectar con MongoDB.\nVerifica que MongoDB esté iniciado.\n\nDetalle: " + e.getMessage());
        }
    }

    // Conecta los controles de la ventana con sus respectivas acciones.
    private void configurarEventos() {
        jButton1.addActionListener(e -> guardarMembresia());
        jButton2.addActionListener(e -> actualizarMembresia());
        jButton3.addActionListener(e -> eliminarMembresia());
        jButton4.addActionListener(e -> limpiarCampos());

        // Cada vez que se cambia el tipo, se actualizan precio, duración y horario
        cmbTipo.addActionListener(e -> llenarDatosDelTipo());

        tblMembresias.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                llenarCamposDesdeTabla();
            }
        });
    }

    /** Lee las membresías de MongoDB y las muestra en la tabla. */
    // Carga las membresías registradas para mostrarlas en la tabla.
    private void cargarTabla() {
        if (coleccion == null) return;
        try {
            modeloTabla.setRowCount(0);
            for (Document doc : coleccion.find().sort(Sorts.ascending("_id"))) {
                Document horario = doc.get("horarios", Document.class);
                String textoHorario = horario == null ? "" :
                        horario.getString("inicio") + "-" + horario.getString("fin");
                List<?> beneficios = doc.getList("beneficios", Object.class);
                String textoBeneficios = beneficios == null ? "" : String.join(", ",
                        beneficios.stream().map(String::valueOf).toArray(String[]::new));
                modeloTabla.addRow(new Object[]{
                    doc.get("_id"), doc.get("clienteId"), doc.get("tipo"),
                    doc.get("precio"), doc.get("duracionMeses"),
                    textoBeneficios, textoHorario,
                    Boolean.TRUE.equals(doc.getBoolean("activa")) ? "Sí" : "No"
                });
            }
        } catch (Exception e) {
            mostrarError("No se pudieron cargar las membresías:\n" + e.getMessage());
        }
    }

    // Registra una membresía nueva después de validar sus datos.
    private void guardarMembresia() {
        if (coleccion == null) return;
        if (!camposValidos(false)) return;
        try {
            int nuevoId = siguienteId();
            coleccion.insertOne(crearDocumentoDesdeCampos(nuevoId));
            JOptionPane.showMessageDialog(this, "Membresía guardada correctamente. ID: " + nuevoId,
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo guardar la membresía:\n" + e.getMessage());
        }
    }

    // Guarda los cambios realizados en la membresía seleccionada.
    private void actualizarMembresia() {
        if (coleccion == null) return;
        if (idSeleccionado == null) {
            mostrarError("Selecciona una membresía de la tabla antes de actualizar.");
            return;
        }
        if (!camposValidos(true)) return;
        try {
            Document datos = crearDocumentoDesdeCampos(idSeleccionado);
            UpdateResult resultado = coleccion.updateOne(Filters.eq("_id", idSeleccionado),
                    Updates.combine(
                            Updates.set("clienteId", datos.get("clienteId")),
                            Updates.set("tipo", datos.get("tipo")),
                            Updates.set("precio", datos.get("precio")),
                            Updates.set("duracionMeses", datos.get("duracionMeses")),
                            Updates.set("beneficios", datos.get("beneficios")),
                            Updates.set("horarios", datos.get("horarios")),
                            Updates.set("activa", datos.get("activa"))));
            if (resultado.getMatchedCount() == 0) {
                mostrarError("No existe la membresía seleccionada.");
                return;
            }
            JOptionPane.showMessageDialog(this, "Membresía actualizada correctamente.",
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo actualizar la membresía:\n" + e.getMessage());
        }
    }

    // Elimina la membresía seleccionada de la colección.
    private void eliminarMembresia() {
        if (coleccion == null) return;
        if (idSeleccionado == null) {
            mostrarError("Selecciona una membresía de la tabla antes de eliminar.");
            return;
        }
        int confirmacion = JOptionPane.showConfirmDialog(this,
                "¿Seguro que deseas eliminar la membresía con ID " + idSeleccionado + "?",
                "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmacion != JOptionPane.YES_OPTION) return;
        try {
            DeleteResult resultado = coleccion.deleteOne(Filters.eq("_id", idSeleccionado));
            if (resultado.getDeletedCount() == 0) {
                mostrarError("No se encontró la membresía para eliminar.");
                return;
            }
            JOptionPane.showMessageDialog(this, "Membresía eliminada correctamente.",
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo eliminar la membresía:\n" + e.getMessage());
        }
    }

    /** Siguiente _id disponible: el mayor existente + 1. */
    private int siguienteId() {
        Document ultimo = coleccion.find().sort(Sorts.descending("_id")).first();
        if (ultimo == null || !(ultimo.get("_id") instanceof Number)) return 1;
        return ((Number) ultimo.get("_id")).intValue() + 1;
    }

    // Llena precio, duración y horario según el tipo elegido en el ComboBox.
    private void llenarDatosDelTipo() {
        int posicion = cmbTipo.getSelectedIndex();
        if (posicion < 0) return;
        tfPrecio.setText(String.valueOf(PRECIOS[posicion]));
        tfDuracion.setText(String.valueOf(DURACIONES[posicion]));
        tfHorario.setText(HORARIOS[posicion]);
    }

    /** Convierte el texto del precio a número (entero si no tiene decimales). */
    private Object leerPrecio() {
        double p = Double.parseDouble(tfPrecio.getText().trim().replace(',', '.'));
        return (p == Math.floor(p)) ? (Object) (int) p : (Object) p;
    }

    /** Arma el documento de MongoDB con lo que hay escrito en los campos. */
    // Convierte la información de los campos en un documento de MongoDB.
    private Document crearDocumentoDesdeCampos(int id) {
        List<String> beneficios = new ArrayList<>();
        for (String parte : tfBeneficios.getText().split(",")) {
            if (!parte.trim().isEmpty()) beneficios.add(parte.trim());
        }
        String[] h = tfHorario.getText().trim().split("-");
        Document horarios = new Document("inicio", h[0].trim()).append("fin", h[1].trim());
        return new Document("_id", id)
                .append("clienteId", ListasCombo.obtenerId(cmbCliente))
                .append("tipo", cmbTipo.getSelectedItem().toString())
                .append("precio", leerPrecio())
                .append("duracionMeses", Integer.parseInt(tfDuracion.getText().trim()))
                .append("beneficios", beneficios)
                .append("horarios", horarios)
                .append("activa", chkActivo.isSelected());
    }

    // Revisa que los campos requeridos y sus valores sean correctos.
    private boolean camposValidos(boolean paraActualizar) {
        if (paraActualizar && idSeleccionado == null) {
            mostrarError("Selecciona una membresía de la tabla.");
            return false;
        }
        if (ListasCombo.obtenerId(cmbCliente) == null) {
            mostrarError("Elige un cliente de la lista.");
            return false;
        }
        // El tipo, el precio, la duración y el horario no se validan:
        // el tipo se elige de una lista y los otros tres los pone el programa.
        // El cliente tampoco necesita comprobarse: se elige de una lista de clientes que existen.
        return true;
    }

    private void llenarCamposDesdeTabla() {
        int filaVista = tblMembresias.getSelectedRow();
        if (filaVista < 0) return;
        int fila = tblMembresias.convertRowIndexToModel(filaVista);
        idSeleccionado = Integer.valueOf(modeloTabla.getValueAt(fila, 0).toString());
        ListasCombo.seleccionarPorId(cmbCliente, textoCelda(fila, 1));
        cmbTipo.setSelectedItem(textoCelda(fila, 2));
        tfPrecio.setText(textoCelda(fila, 3));
        tfDuracion.setText(textoCelda(fila, 4));
        tfBeneficios.setText(textoCelda(fila, 5));
        tfHorario.setText(textoCelda(fila, 6));
        chkActivo.setSelected("Sí".equals(textoCelda(fila, 7)));
    }

    private String textoCelda(int fila, int columna) {
        Object valor = modeloTabla.getValueAt(fila, columna);
        return valor == null ? "" : valor.toString();
    }

    private void limpiarCampos() {
        idSeleccionado = null;
        cmbCliente.setSelectedIndex(-1); // ningún cliente elegido
        cmbTipo.setSelectedIndex(0); // vuelve al primer tipo (Básica)
        llenarDatosDelTipo();
        tfObjetivos.setText("");
        tfBeneficios.setText("");
        chkActivo.setSelected(true);
        tblMembresias.clearSelection();
        cmbCliente.requestFocusInWindow();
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

        panelCampos = new javax.swing.JPanel();
        lblNombre = new javax.swing.JLabel();
        lblEdad = new javax.swing.JLabel();
        lblTelefono = new javax.swing.JLabel();
        lblCorreo = new javax.swing.JLabel();
        lblObjetivos = new javax.swing.JLabel();
        lblActivo = new javax.swing.JLabel();
        cmbCliente = new javax.swing.JComboBox<>();
        cmbTipo = new javax.swing.JComboBox<>();
        tfPrecio = new javax.swing.JTextField();
        tfDuracion = new javax.swing.JTextField();
        tfObjetivos = new javax.swing.JTextField();
        chkActivo = new javax.swing.JCheckBox();
        jLabel1 = new javax.swing.JLabel();
        tfBeneficios = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        tfHorario = new javax.swing.JTextField();
        panelTabla = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblMembresias = new javax.swing.JTable();
        jPanel1 = new javax.swing.JPanel();
        jButton1 = new javax.swing.JButton();
        jButton2 = new javax.swing.JButton();
        jButton3 = new javax.swing.JButton();
        jButton4 = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setResizable(false);

        panelCampos.setBackground(new java.awt.Color(255, 255, 255));
        panelCampos.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        lblNombre.setBackground(new java.awt.Color(27, 43, 75));
        lblNombre.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblNombre.setText("ClienteID :");

        lblEdad.setBackground(new java.awt.Color(27, 43, 75));
        lblEdad.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblEdad.setText("Tipo :");

        lblTelefono.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblTelefono.setText("Precio :");

        lblCorreo.setBackground(new java.awt.Color(27, 43, 75));
        lblCorreo.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblCorreo.setText("Duracion (meses) : ");

        lblObjetivos.setBackground(new java.awt.Color(27, 43, 75));
        lblObjetivos.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblObjetivos.setText("Objetivos : ");

        lblActivo.setBackground(new java.awt.Color(27, 43, 75));
        lblActivo.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblActivo.setText("Estado :");

        cmbCliente.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cmbCliente.setForeground(new java.awt.Color(27, 43, 75));

        cmbTipo.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cmbTipo.setForeground(new java.awt.Color(27, 43, 75));
        cmbTipo.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Básica", "Premium", "Anual", "Estudiante", "Familiar" }));

        tfPrecio.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfPrecio.setForeground(new java.awt.Color(27, 43, 75));
        tfPrecio.setEditable(false);

        tfDuracion.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfDuracion.setForeground(new java.awt.Color(27, 43, 75));
        tfDuracion.setEditable(false);

        tfObjetivos.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfObjetivos.setForeground(new java.awt.Color(27, 43, 75));

        chkActivo.setSelected(true);
        chkActivo.setText("Activo");

        jLabel1.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel1.setText("Beneficios : ");

        tfBeneficios.addActionListener(this::tfBeneficiosActionPerformed);

        jLabel2.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jLabel2.setText("Horario : ");

        tfHorario.setEditable(false);

        javax.swing.GroupLayout panelCamposLayout = new javax.swing.GroupLayout(panelCampos);
        panelCampos.setLayout(panelCamposLayout);
        panelCamposLayout.setHorizontalGroup(
            panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelCamposLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblNombre)
                    .addComponent(lblTelefono)
                    .addComponent(lblObjetivos)
                    .addComponent(jLabel2))
                .addGap(6, 6, 6)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(cmbCliente, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                    .addComponent(tfPrecio, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                    .addComponent(tfObjetivos, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                    .addComponent(tfHorario, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE))
                .addGap(24, 24, 24)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblEdad)
                    .addComponent(lblCorreo)
                    .addComponent(jLabel1)
                    .addComponent(lblActivo))
                .addGap(6, 6, 6)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(cmbTipo, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                    .addComponent(tfDuracion, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                    .addComponent(tfBeneficios, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                    .addComponent(chkActivo))
                .addGap(12, 12, 12))
        );

        panelCamposLayout.setVerticalGroup(
            panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelCamposLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblNombre)
                    .addComponent(cmbCliente, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblEdad)
                    .addComponent(cmbTipo, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblTelefono)
                    .addComponent(tfPrecio, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblCorreo)
                    .addComponent(tfDuracion, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblObjetivos)
                    .addComponent(tfObjetivos, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel1)
                    .addComponent(tfBeneficios, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel2)
                    .addComponent(tfHorario, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblActivo)
                    .addComponent(chkActivo))
                .addGap(12, 12, 12))
        );

        panelTabla.setBackground(new java.awt.Color(255, 255, 255));
        panelTabla.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        tblMembresias.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null}
            },
            new String [] {
                "ClienteID", "Tipo", "Precio", "Duracion", "Objetivos", "Beneficios", "Activo", "Horario"
            }
        ));
        jScrollPane1.setViewportView(tblMembresias);

        javax.swing.GroupLayout panelTablaLayout = new javax.swing.GroupLayout(panelTabla);
        panelTabla.setLayout(panelTablaLayout);
        panelTablaLayout.setHorizontalGroup(
            panelTablaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelTablaLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 580, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        panelTablaLayout.setVerticalGroup(
            panelTablaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, panelTablaLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 233, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(200, 200, 200))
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
                    .addComponent(panelTabla, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(panelCampos, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(panelCampos, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(panelTabla, javax.swing.GroupLayout.PREFERRED_SIZE, 252, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void tfBeneficiosActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_tfBeneficiosActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_tfBeneficiosActionPerformed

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
        java.awt.EventQueue.invokeLater(() -> new MenuMembresias().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JCheckBox chkActivo;
    private javax.swing.JComboBox<String> cmbCliente;
    private javax.swing.JComboBox<String> cmbTipo;
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JButton jButton3;
    private javax.swing.JButton jButton4;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblActivo;
    private javax.swing.JLabel lblCorreo;
    private javax.swing.JLabel lblEdad;
    private javax.swing.JLabel lblNombre;
    private javax.swing.JLabel lblObjetivos;
    private javax.swing.JLabel lblTelefono;
    private javax.swing.JPanel panelCampos;
    private javax.swing.JPanel panelTabla;
    private javax.swing.JTable tblMembresias;
    private javax.swing.JTextField tfBeneficios;
    private javax.swing.JTextField tfDuracion;
    private javax.swing.JTextField tfHorario;
    private javax.swing.JTextField tfObjetivos;
    private javax.swing.JTextField tfPrecio;
    // End of variables declaration//GEN-END:variables
}
