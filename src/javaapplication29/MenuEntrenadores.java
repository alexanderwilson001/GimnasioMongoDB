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

public class MenuEntrenadores extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(MenuEntrenadores.class.getName());

    private MongoCollection<Document> coleccion;
    private DefaultTableModel modeloTabla;
    private Integer idSeleccionado = null;

    public MenuEntrenadores() {
        initComponents();
        setLocationRelativeTo(null);

        modeloTabla = (DefaultTableModel) tblEntrenadores.getModel();
        modeloTabla.setColumnIdentifiers(new Object[]{
            "ID", "Nombre", "Experiencia", "Especialidad", "Horario", "Certificaciones", "Activo"});
        modeloTabla.setRowCount(0);
        tblEntrenadores.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblEntrenadores.setRowHeight(24);

        // Tabla con barras de desplazamiento y columnas con ancho propio (no apretadas)
        tblEntrenadores.setAutoResizeMode(javax.swing.JTable.AUTO_RESIZE_OFF);
        int[] anchos = {50, 150, 95, 130, 110, 160, 60};
        for (int i = 0; i < anchos.length; i++) {
            tblEntrenadores.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        tblEntrenadores.getTableHeader().setFont(new java.awt.Font("Segoe UI", 1, 13));
        tblEntrenadores.setGridColor(new java.awt.Color(220, 220, 220));
        jScrollPane1.setVerticalScrollBarPolicy(javax.swing.ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        jScrollPane1.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        tblEntrenadores.setDefaultEditor(Object.class, null); // las celdas solo se leen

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
            coleccion = ConexionMongoDB.obtenerConexion().getCollection("entrenadores");
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo conectar con MongoDB.\nVerifica que MongoDB esté iniciado.\n\nDetalle: " + e.getMessage());
        }
    }

    // Asigna a cada botón la acción correspondiente.
    private void configurarEventos() {
        jButton1.addActionListener(e -> guardarEntrenador());
        jButton2.addActionListener(e -> actualizarEntrenador());
        jButton3.addActionListener(e -> eliminarEntrenador());
        jButton4.addActionListener(e -> limpiarCampos());

        tblEntrenadores.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                llenarCamposDesdeTabla();
            }
        });
    }

    /** Lee los entrenadores de MongoDB y los muestra en la tabla. */
    // Obtiene los entrenadores almacenados y los presenta en la tabla.
    private void cargarTabla() {
        if (coleccion == null) return;
        try {
            modeloTabla.setRowCount(0);
            for (Document doc : coleccion.find().sort(Sorts.ascending("_id"))) {
                Document horario = doc.get("horario", Document.class);
                String textoHorario = horario == null ? "" :
                        horario.getString("entrada") + "-" + horario.getString("salida");
                List<?> certs = doc.getList("certificaciones", Object.class);
                String textoCerts = certs == null ? "" : String.join(", ",
                        certs.stream().map(String::valueOf).toArray(String[]::new));
                modeloTabla.addRow(new Object[]{
                    doc.get("_id"), doc.get("nombre"), doc.get("experiencia"),
                    doc.get("especialidad"), textoHorario, textoCerts,
                    Boolean.TRUE.equals(doc.getBoolean("activo")) ? "Sí" : "No"
                });
            }
        } catch (Exception e) {
            mostrarError("No se pudieron cargar los entrenadores:\n" + e.getMessage());
        }
    }

    // Guarda un entrenador nuevo si la información ingresada es válida.
    private void guardarEntrenador() {
        if (coleccion == null) return;
        if (!camposValidos(false)) return;
        try {
            int nuevoId = siguienteId();
            coleccion.insertOne(crearDocumentoDesdeCampos(nuevoId));
            JOptionPane.showMessageDialog(this, "Entrenador guardado correctamente. ID: " + nuevoId,
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo guardar el entrenador:\n" + e.getMessage());
        }
    }

    // Actualiza los datos del entrenador seleccionado.
    private void actualizarEntrenador() {
        if (coleccion == null) return;
        if (idSeleccionado == null) {
            mostrarError("Selecciona un entrenador de la tabla antes de actualizar.");
            return;
        }
        if (!camposValidos(true)) return;
        try {
            Document datos = crearDocumentoDesdeCampos(idSeleccionado);
            UpdateResult resultado = coleccion.updateOne(Filters.eq("_id", idSeleccionado),
                    Updates.combine(
                            Updates.set("nombre", datos.get("nombre")),
                            Updates.set("especialidad", datos.get("especialidad")),
                            Updates.set("experiencia", datos.get("experiencia")),
                            Updates.set("activo", datos.get("activo")),
                            Updates.set("certificaciones", datos.get("certificaciones")),
                            Updates.set("horario", datos.get("horario"))));
            if (resultado.getMatchedCount() == 0) {
                mostrarError("No existe el entrenador seleccionado.");
                return;
            }
            JOptionPane.showMessageDialog(this, "Entrenador actualizado correctamente.",
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo actualizar el entrenador:\n" + e.getMessage());
        }
    }

    // Borra de MongoDB el entrenador que se haya seleccionado.
    private void eliminarEntrenador() {
        if (coleccion == null) return;
        if (idSeleccionado == null) {
            mostrarError("Selecciona un entrenador de la tabla antes de eliminar.");
            return;
        }
        if (!puedeEliminar()) return;
        int confirmacion = JOptionPane.showConfirmDialog(this,
                "¿Seguro que deseas eliminar el entrenador con ID " + idSeleccionado + "?",
                "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmacion != JOptionPane.YES_OPTION) return;
        try {
            DeleteResult resultado = coleccion.deleteOne(Filters.eq("_id", idSeleccionado));
            if (resultado.getDeletedCount() == 0) {
                mostrarError("No se encontró el entrenador para eliminar.");
                return;
            }
            JOptionPane.showMessageDialog(this, "Entrenador eliminado correctamente.",
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo eliminar el entrenador:\n" + e.getMessage());
        }
    }

    // Revisa que el entrenador no tenga planes asignados; si los tiene, avisa y no se puede borrar.
    private boolean puedeEliminar() {
        try {
            long planes = ConexionMongoDB.obtenerConexion().getCollection("plan_entrenamientos")
                    .countDocuments(Filters.eq("entrenadorId", idSeleccionado));
            if (planes > 0) {
                mostrarError("No se puede eliminar este entrenador porque tiene "
                        + planes + " plan(es) de entrenamiento asignado(s).\n"
                        + "Elimina o reasigna esos planes y vuelve a intentarlo.");
                return false;
            }
        } catch (Exception e) {
            mostrarError("No se pudo verificar si el entrenador tiene planes:\n" + e.getMessage());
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
        List<String> certificaciones = new ArrayList<>();
        for (String parte : tfCertificaciones.getText().split(",")) {
            if (!parte.trim().isEmpty()) certificaciones.add(parte.trim());
        }
        String[] h = tfHorario.getText().trim().split("-");
        Document horario = new Document("entrada", h[0].trim()).append("salida", h[1].trim());
        return new Document("_id", id)
                .append("nombre", tfNombreEntrenador.getText().trim())
                .append("especialidad", tfEspecialidad.getText().trim())
                .append("experiencia", Integer.parseInt(tfExperiencia.getText().trim()))
                .append("activo", chkActivo.isSelected())
                .append("certificaciones", certificaciones)
                .append("horario", horario);
    }

    // Comprueba que los datos necesarios estén completos y tengan el formato esperado.
    private boolean camposValidos(boolean paraActualizar) {
        if (paraActualizar && idSeleccionado == null) {
            mostrarError("Selecciona un entrenador de la tabla.");
            return false;
        }
        if (tfNombreEntrenador.getText().trim().isEmpty()
                || tfExperiencia.getText().trim().isEmpty()
                || tfEspecialidad.getText().trim().isEmpty()
                || tfHorario.getText().trim().isEmpty()) {
            mostrarError("Nombre, experiencia, especialidad y horario son obligatorios.");
            return false;
        }
        try {
            int experiencia = Integer.parseInt(tfExperiencia.getText().trim());
            if (experiencia < 0) {
                mostrarError("La experiencia no puede ser negativa.");
                return false;
            }
            if (experiencia > 60) {
                mostrarError("La experiencia no puede ser mayor que 60 años.");
                return false;
            }
        } catch (NumberFormatException e) {
            mostrarError("La experiencia debe ser un número entero.");
            return false;
        }
        if (!tfHorario.getText().trim().matches("^\\d{2}:\\d{2}-\\d{2}:\\d{2}$")) {
            mostrarError("El horario debe tener el formato 08:00-16:00.");
            return false;
        }
        return true;
    }

    private void llenarCamposDesdeTabla() {
        int filaVista = tblEntrenadores.getSelectedRow();
        if (filaVista < 0) return;
        int fila = tblEntrenadores.convertRowIndexToModel(filaVista);
        idSeleccionado = Integer.valueOf(modeloTabla.getValueAt(fila, 0).toString());
        tfNombreEntrenador.setText(textoCelda(fila, 1));
        tfExperiencia.setText(textoCelda(fila, 2));
        tfEspecialidad.setText(textoCelda(fila, 3));
        tfHorario.setText(textoCelda(fila, 4));
        tfCertificaciones.setText(textoCelda(fila, 5));
        chkActivo.setSelected("Sí".equals(textoCelda(fila, 6)));
    }

    private String textoCelda(int fila, int columna) {
        Object valor = modeloTabla.getValueAt(fila, columna);
        return valor == null ? "" : valor.toString();
    }

    private void limpiarCampos() {
        idSeleccionado = null;
        tfNombreEntrenador.setText("");
        tfExperiencia.setText("");
        tfEspecialidad.setText("");
        tfHorario.setText("");
        tfCertificaciones.setText("");
        chkActivo.setSelected(true);
        tblEntrenadores.clearSelection();
        tfNombreEntrenador.requestFocusInWindow();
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
        tblEntrenadores = new javax.swing.JTable();
        panelCampos = new javax.swing.JPanel();
        lblNombre = new javax.swing.JLabel();
        lblEdad = new javax.swing.JLabel();
        lblTelefono = new javax.swing.JLabel();
        lblCorreo = new javax.swing.JLabel();
        lblObjetivos = new javax.swing.JLabel();
        lblActivo = new javax.swing.JLabel();
        tfNombreEntrenador = new javax.swing.JTextField();
        tfExperiencia = new javax.swing.JTextField();
        tfEspecialidad = new javax.swing.JTextField();
        tfHorario = new javax.swing.JTextField();
        tfCertificaciones = new javax.swing.JTextField();
        chkActivo = new javax.swing.JCheckBox();
        jPanel1 = new javax.swing.JPanel();
        jButton1 = new javax.swing.JButton();
        jButton2 = new javax.swing.JButton();
        jButton3 = new javax.swing.JButton();
        jButton4 = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setResizable(false);

        panelTabla.setBackground(new java.awt.Color(255, 255, 255));
        panelTabla.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        tblEntrenadores.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null}
            },
            new String [] {
                "ID", "Nombre", "Expeciencia", "Especialidad", "Horario", "Certificaciones", "Activo"
            }
        ));
        jScrollPane1.setViewportView(tblEntrenadores);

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

        panelCampos.setBackground(new java.awt.Color(255, 255, 255));
        panelCampos.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        lblNombre.setBackground(new java.awt.Color(27, 43, 75));
        lblNombre.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblNombre.setText("Nombre : ");

        lblEdad.setBackground(new java.awt.Color(27, 43, 75));
        lblEdad.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblEdad.setText("Experiencia : ");

        lblTelefono.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblTelefono.setText("Especialidad :");

        lblCorreo.setBackground(new java.awt.Color(27, 43, 75));
        lblCorreo.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblCorreo.setText("Horario :");

        lblObjetivos.setBackground(new java.awt.Color(27, 43, 75));
        lblObjetivos.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblObjetivos.setText("Certificaciones :");

        lblActivo.setBackground(new java.awt.Color(27, 43, 75));
        lblActivo.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblActivo.setText("Estado :");

        tfNombreEntrenador.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfNombreEntrenador.setForeground(new java.awt.Color(27, 43, 75));

        tfExperiencia.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfExperiencia.setForeground(new java.awt.Color(27, 43, 75));
        tfExperiencia.addActionListener(this::tfExperienciaActionPerformed);

        tfEspecialidad.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfEspecialidad.setForeground(new java.awt.Color(27, 43, 75));

        tfHorario.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfHorario.setForeground(new java.awt.Color(27, 43, 75));

        tfCertificaciones.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfCertificaciones.setForeground(new java.awt.Color(27, 43, 75));

        chkActivo.setSelected(true);
        chkActivo.setText("Activo");

        javax.swing.GroupLayout panelCamposLayout = new javax.swing.GroupLayout(panelCampos);
        panelCampos.setLayout(panelCamposLayout);
        panelCamposLayout.setHorizontalGroup(
            panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelCamposLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblNombre)
                    .addComponent(lblTelefono)
                    .addComponent(lblObjetivos))
                .addGap(6, 6, 6)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(tfNombreEntrenador)
                    .addComponent(tfEspecialidad)
                    .addComponent(tfCertificaciones))
                .addGap(24, 24, 24)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblEdad)
                    .addComponent(lblCorreo)
                    .addComponent(lblActivo))
                .addGap(6, 6, 6)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(tfExperiencia)
                    .addComponent(tfHorario)
                    .addComponent(chkActivo))
                .addGap(12, 12, 12))
        );
        panelCamposLayout.setVerticalGroup(
            panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelCamposLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblNombre)
                    .addComponent(tfNombreEntrenador, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblEdad)
                    .addComponent(tfExperiencia, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblTelefono)
                    .addComponent(tfEspecialidad, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblCorreo)
                    .addComponent(tfHorario, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblObjetivos)
                    .addComponent(tfCertificaciones, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblActivo)
                    .addComponent(chkActivo))
                .addGap(12, 12, 12))
        );

        jPanel1.setBackground(new java.awt.Color(153, 153, 153));
        jPanel1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        jButton1.setBackground(new java.awt.Color(22, 166, 161));
        jButton1.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        jButton1.setForeground(new java.awt.Color(255, 255, 255));
        jButton1.setText("Guardar");
        jButton1.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jButton1.addActionListener(this::jButton1ActionPerformed);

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
                .addComponent(panelTabla, javax.swing.GroupLayout.PREFERRED_SIZE, 252, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void tfExperienciaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_tfExperienciaActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_tfExperienciaActionPerformed

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jButton1ActionPerformed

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
        java.awt.EventQueue.invokeLater(() -> new MenuEntrenadores().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JCheckBox chkActivo;
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JButton jButton3;
    private javax.swing.JButton jButton4;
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
    private javax.swing.JTable tblEntrenadores;
    private javax.swing.JTextField tfCertificaciones;
    private javax.swing.JTextField tfEspecialidad;
    private javax.swing.JTextField tfExperiencia;
    private javax.swing.JTextField tfHorario;
    private javax.swing.JTextField tfNombreEntrenador;
    // End of variables declaration//GEN-END:variables
}
