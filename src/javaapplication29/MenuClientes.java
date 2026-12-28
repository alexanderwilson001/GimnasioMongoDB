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



public class MenuClientes extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(MenuClientes.class.getName());
    private MongoCollection<Document> coleccion;
    private DefaultTableModel modeloTabla;
    private Integer idSeleccionado = null;

    /**
     * Creates new form MenuClientes
     */
    
  
    
    public MenuClientes() {
        
        initComponents();
            addWindowListener(new java.awt.event.WindowAdapter() {
           @Override
          public void windowClosed(java.awt.event.WindowEvent e) {
          for (java.awt.Frame f : java.awt.Frame.getFrames()) {
            if (f instanceof MenuPrincipal) f.setVisible(true);
            }
             }
            });
        
        setLocationRelativeTo(null);
        
        // Los nombres de estos componentes corresponden al formulario visual actual.
        modeloTabla = (DefaultTableModel) tblClientes.getModel();
        modeloTabla.setRowCount(0);
        tblClientes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblClientes.setRowHeight(24);

        // Tabla con barras de desplazamiento y columnas con ancho propio (no apretadas)
        tblClientes.setAutoResizeMode(javax.swing.JTable.AUTO_RESIZE_OFF);
        int[] anchos = {50, 150, 55, 110, 190, 170, 60};
        for (int i = 0; i < anchos.length; i++) {
            tblClientes.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        tblClientes.getTableHeader().setFont(new java.awt.Font("Segoe UI", 1, 13));
        tblClientes.setGridColor(new java.awt.Color(220, 220, 220));
        jScrollPane1.setVerticalScrollBarPolicy(javax.swing.ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        jScrollPane1.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);

        configurarEventos();

        try {
            coleccion = ConexionMongoDB.obtenerConexion().getCollection("clientes");
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo conectar con MongoDB.\nVerifica que MongoDB esté iniciado.\n\nDetalle: " + e.getMessage());
        }
    }

    // Relaciona los botones y la tabla con las acciones que debe ejecutar cada uno.
    private void configurarEventos() {
        jButton1.addActionListener(e -> guardarCliente());
        jButton2.addActionListener(e -> actualizarCliente());
        jButton3.addActionListener(e -> eliminarCliente());
        jButton4.addActionListener(e -> limpiarCampos());

        tblClientes.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                llenarCamposDesdeTabla();
            }
        });
    }

    /** Lee los documentos existentes y presenta sus datos en la tabla. */
    // Consulta los clientes en MongoDB y muestra sus datos en la tabla.
    private void cargarTabla() {
        if (coleccion == null) return;
        try {
            modeloTabla.setRowCount(0);
            for (Document doc : coleccion.find().sort(Sorts.ascending("_id"))) {
                Document contacto = doc.get("contacto", Document.class);
                Object telefono = contacto == null ? "" : contacto.get("telefono");
                Object correo = contacto == null ? "" : contacto.get("correo");
                List<?> objetivos = doc.getList("objetivos", Object.class);
                String textoObjetivos = objetivos == null ? "" : String.join(", ",
                        objetivos.stream().map(String::valueOf).toArray(String[]::new));
                modeloTabla.addRow(new Object[]{
                    doc.get("_id"), doc.get("nombre"), doc.get("edad"),
                    telefono, correo, textoObjetivos,
                    Boolean.TRUE.equals(doc.getBoolean("activo")) ? "Sí" : "No"
                });
            }
        } catch (Exception e) {
            mostrarError("No se pudieron cargar los clientes:\n" + e.getMessage());
        }
    }

    // Registra un cliente nuevo después de comprobar que los datos sean válidos.
    private void guardarCliente() {
        if (!camposValidos(false)) return;
        try {
            int nuevoId = siguienteId();
            coleccion.insertOne(crearDocumentoDesdeCampos(nuevoId));
            JOptionPane.showMessageDialog(this, "Cliente guardado correctamente. ID: " + nuevoId,
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo guardar el cliente:\n" + e.getMessage());
        }
    }

    // Modifica el registro del cliente seleccionado utilizando su ID.
    private void actualizarCliente() {
        if (idSeleccionado == null) {
            mostrarError("Selecciona un cliente de la tabla antes de actualizar.");
            return;
        }
        if (!camposValidos(true)) return;
        try {
            Document datos = crearDocumentoDesdeCampos(idSeleccionado);
            UpdateResult resultado = coleccion.updateOne(Filters.eq("_id", idSeleccionado),
                    Updates.combine(
                            Updates.set("nombre", datos.get("nombre")),
                            Updates.set("edad", datos.get("edad")),
                            Updates.set("activo", datos.get("activo")),
                            Updates.set("objetivos", datos.get("objetivos")),
                            Updates.set("contacto", datos.get("contacto"))));
            if (resultado.getMatchedCount() == 0) {
                mostrarError("No existe el cliente seleccionado.");
                return;
            }
            JOptionPane.showMessageDialog(this, "Cliente actualizado correctamente.",
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo actualizar el cliente:\n" + e.getMessage());
        }
    }

    // Elimina de la base de datos el cliente seleccionado.
    private void eliminarCliente() {
        if (idSeleccionado == null) {
            mostrarError("Selecciona un cliente de la tabla antes de eliminar.");
            return;
        }
        if (!puedeEliminar()) return;
        int confirmacion = JOptionPane.showConfirmDialog(this,
                "¿Seguro que deseas eliminar el cliente con ID " + idSeleccionado + "?",
                "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirmacion != JOptionPane.YES_OPTION) return;
        try {
            DeleteResult resultado = coleccion.deleteOne(Filters.eq("_id", idSeleccionado));
            if (resultado.getDeletedCount() == 0) {
                mostrarError("No se encontró el cliente para eliminar.");
                return;
            }
            JOptionPane.showMessageDialog(this, "Cliente eliminado correctamente.",
                    "Información", JOptionPane.INFORMATION_MESSAGE);
            limpiarCampos();
            cargarTabla();
        } catch (Exception e) {
            mostrarError("No se pudo eliminar el cliente:\n" + e.getMessage());
        }
    }

    // Revisa que el cliente no tenga membresías ni planes; si los tiene, avisa y no se puede borrar.
    private boolean puedeEliminar() {
        try {
            long membresias = ConexionMongoDB.obtenerConexion().getCollection("membresias")
                    .countDocuments(Filters.eq("clienteId", idSeleccionado));
            long planes = ConexionMongoDB.obtenerConexion().getCollection("plan_entrenamientos")
                    .countDocuments(Filters.eq("clienteId", idSeleccionado));
            if (membresias > 0 || planes > 0) {
                mostrarError("No se puede eliminar este cliente porque tiene "
                        + membresias + " membresía(s) y " + planes + " plan(es) de entrenamiento.\n"
                        + "Elimina primero esos registros y vuelve a intentarlo.");
                return false;
            }
        } catch (Exception e) {
            mostrarError("No se pudo verificar si el cliente tiene registros relacionados:\n" + e.getMessage());
            return false;
        }
        return true;
    }

    private int siguienteId() {
        Document ultimo = coleccion.find().sort(Sorts.descending("_id")).first();
        if (ultimo == null || !(ultimo.get("_id") instanceof Number)) return 1;
        return ((Number) ultimo.get("_id")).intValue() + 1;
    }

    // Organiza los valores de los campos en un documento que MongoDB puede guardar.
    private Document crearDocumentoDesdeCampos(int id) {
        List<String> objetivos = new ArrayList<>();
        for (String parte : tfObjetivos.getText().split(",")) {
            if (!parte.trim().isEmpty()) objetivos.add(parte.trim());
        }
        Document contacto = new Document("telefono", tfTelefono.getText().trim())
                .append("correo", tfCorreo.getText().trim());
        return new Document("_id", id)
                .append("nombre", tfNombre.getText().trim())
                .append("edad", Integer.parseInt(tfEdad.getText().trim()))
                .append("activo", chkActivo.isSelected())
                .append("objetivos", objetivos)
                .append("contacto", contacto);
    }

    // Verifica que los campos obligatorios tengan información correcta.
    private boolean camposValidos(boolean paraActualizar) {
        if (paraActualizar && idSeleccionado == null) {
            mostrarError("Selecciona un cliente de la tabla.");
            return false;
        }
        if (tfNombre.getText().trim().isEmpty()
                || tfEdad.getText().trim().isEmpty()
                || tfTelefono.getText().trim().isEmpty()
                || tfCorreo.getText().trim().isEmpty()) {
            mostrarError("Nombre, edad, teléfono y correo son obligatorios.");
            return false;
        }
        try {
            int edad = Integer.parseInt(tfEdad.getText().trim());
            if (edad <= 0) {
                mostrarError("La edad debe ser mayor que cero.");
                return false;
            }
            if (edad > 100) {
                mostrarError("La edad no puede ser mayor que 100.");
                return false;
            }
        } catch (NumberFormatException e) {
            mostrarError("La edad debe ser un número entero.");
            return false;
        }
        if (!tfCorreo.getText().trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            mostrarError("El correo no tiene un formato válido.");
            return false;
        }
        return true;
    }

    private void llenarCamposDesdeTabla() {
        int filaVista = tblClientes.getSelectedRow();
        if (filaVista < 0) return;
        int fila = tblClientes.convertRowIndexToModel(filaVista);
        idSeleccionado = Integer.valueOf(modeloTabla.getValueAt(fila, 0).toString());
        tfNombre.setText(textoCelda(fila, 1));
        tfEdad.setText(textoCelda(fila, 2));
        tfTelefono.setText(textoCelda(fila, 3));
        tfCorreo.setText(textoCelda(fila, 4));
        tfObjetivos.setText(textoCelda(fila, 5));
        chkActivo.setSelected("Sí".equals(textoCelda(fila, 6)));
    }

    private String textoCelda(int fila, int columna) {
        Object valor = modeloTabla.getValueAt(fila, columna);
        return valor == null ? "" : valor.toString();
    }

    private void limpiarCampos() {
        idSeleccionado = null;
        tfNombre.setText("");
        tfEdad.setText("");
        tfTelefono.setText("");
        tfCorreo.setText("");
        tfObjetivos.setText("");
        chkActivo.setSelected(true);
        tblClientes.clearSelection();
        tfNombre.requestFocusInWindow();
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
        tfNombre = new javax.swing.JTextField();
        tfEdad = new javax.swing.JTextField();
        tfTelefono = new javax.swing.JTextField();
        tfCorreo = new javax.swing.JTextField();
        tfObjetivos = new javax.swing.JTextField();
        chkActivo = new javax.swing.JCheckBox();
        panelTabla = new javax.swing.JPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblClientes = new javax.swing.JTable();
        jPanel1 = new javax.swing.JPanel();
        jButton1 = new javax.swing.JButton();
        jButton2 = new javax.swing.JButton();
        jButton3 = new javax.swing.JButton();
        jButton4 = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Gestion De Clientes");
        setResizable(false);

        panelCampos.setBackground(new java.awt.Color(255, 255, 255));
        panelCampos.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        lblNombre.setBackground(new java.awt.Color(27, 43, 75));
        lblNombre.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblNombre.setText("Nombre : ");

        lblEdad.setBackground(new java.awt.Color(27, 43, 75));
        lblEdad.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblEdad.setText("Edad : ");

        lblTelefono.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblTelefono.setText("Telefono : ");

        lblCorreo.setBackground(new java.awt.Color(27, 43, 75));
        lblCorreo.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblCorreo.setText("Correo : ");

        lblObjetivos.setBackground(new java.awt.Color(27, 43, 75));
        lblObjetivos.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblObjetivos.setText("Objetivos : ");

        lblActivo.setBackground(new java.awt.Color(27, 43, 75));
        lblActivo.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblActivo.setText("Estado :");

        tfNombre.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfNombre.setForeground(new java.awt.Color(27, 43, 75));

        tfEdad.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfEdad.setForeground(new java.awt.Color(27, 43, 75));

        tfTelefono.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfTelefono.setForeground(new java.awt.Color(27, 43, 75));

        tfCorreo.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfCorreo.setForeground(new java.awt.Color(27, 43, 75));

        tfObjetivos.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tfObjetivos.setForeground(new java.awt.Color(27, 43, 75));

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
                    .addComponent(tfNombre, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                    .addComponent(tfTelefono, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                    .addComponent(tfObjetivos, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE))
                .addGap(24, 24, 24)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblEdad)
                    .addComponent(lblCorreo)
                    .addComponent(lblActivo))
                .addGap(6, 6, 6)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(tfEdad, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                    .addComponent(tfCorreo, javax.swing.GroupLayout.DEFAULT_SIZE, 150, Short.MAX_VALUE)
                    .addComponent(chkActivo))
                .addGap(12, 12, 12))
        );

        panelCamposLayout.setVerticalGroup(
            panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(panelCamposLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblNombre)
                    .addComponent(tfNombre, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblEdad)
                    .addComponent(tfEdad, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblTelefono)
                    .addComponent(tfTelefono, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblCorreo)
                    .addComponent(tfCorreo, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(panelCamposLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblObjetivos)
                    .addComponent(tfObjetivos, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblActivo)
                    .addComponent(chkActivo))
                .addGap(12, 12, 12))
        );

        panelTabla.setBackground(new java.awt.Color(255, 255, 255));
        panelTabla.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)));

        tblClientes.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null}
            },
            new String [] {
                "ID", "Nombre", "Edad", "Telefono", "Correo", "Objetivos", "Activo"
            }
        ));
        jScrollPane1.setViewportView(tblClientes);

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

        jButton2.setBackground(new java.awt.Color(0, 153, 153));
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
                .addComponent(panelCampos, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(panelTabla, javax.swing.GroupLayout.PREFERRED_SIZE, 252, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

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
        java.awt.EventQueue.invokeLater(() -> new MenuClientes().setVisible(true));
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
    private javax.swing.JTable tblClientes;
    private javax.swing.JTextField tfCorreo;
    private javax.swing.JTextField tfEdad;
    private javax.swing.JTextField tfNombre;
    private javax.swing.JTextField tfObjetivos;
    private javax.swing.JTextField tfTelefono;
    // End of variables declaration//GEN-END:variables

    void setDatos(String string) {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }
}
