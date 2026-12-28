# Aplicación Gimnasio 🏋️

Aplicación de escritorio para administrar un gimnasio: **clientes, entrenadores, membresías,
planes de entrenamiento y máquinas**, con un módulo de consultas y resúmenes.
Hecha con **Java Swing** y **MongoDB**.

![Java](https://img.shields.io/badge/Java-Swing-orange)
![MongoDB](https://img.shields.io/badge/MongoDB-Java%20Driver-green)
![License](https://img.shields.io/badge/license-MIT-green)

<!-- Agrega aquí una captura de pantalla de la app:
![Captura](docs/captura.png) -->

## ✨ Características

- **Inicio de sesión** con un máximo de 3 intentos.
- **Menú principal** con acceso a cada módulo.
- **CRUD completo** (guardar, actualizar, eliminar y limpiar) de clientes, entrenadores, membresías, planes y máquinas.
- **ID automático** para cada registro nuevo.
- **Precio, duración y horario sugeridos** al elegir el tipo de membresía.
- **Editor de ejercicios** dentro de cada plan (nombre, series, repeticiones y peso).
- **21 consultas y resúmenes**, como búsquedas por nombre, ingresos por tipo de membresía y uso de máquinas.
- **Protección de datos relacionados:** no deja borrar registros que otros están usando.

## ✅ Reglas de validación

| Módulo | Regla |
|---|---|
| Cliente | Nombre, edad, teléfono y correo obligatorios; edad de 1 a 100; correo con formato válido |
| Entrenador | Nombre, experiencia, especialidad y horario obligatorios; experiencia de 0 a 60; horario `08:00-16:00` |
| Membresía | Hay que elegir un cliente |
| Plan | Nombre, fecha (`AAAA-MM-DD`), cliente y entrenador obligatorios |
| Ejercicio | Series y repeticiones mayores que 0; peso de 0 o más |
| Máquina | Nombre único; marca, zona, cantidad (1 a 100) y piso (0 a 20) obligatorios |

| No se puede eliminar | Si |
|---|---|
| Un cliente | Tiene membresías o planes |
| Un entrenador | Tiene planes asignados |
| Una máquina | La usa algún plan (tampoco se puede cambiar su nombre) |

### Tipos de membresía

| Tipo | Precio | Duración | Horario |
|---|---|---|---|
| Básica | 20 | 1 mes | 06:00-12:00 |
| Premium | 45 | 3 meses | 06:00-22:00 |
| Anual | 150 | 12 meses | 05:00-23:00 |
| Estudiante | 15 | 1 mes | 08:00-20:00 |
| Familiar | 80 | 3 meses | 06:00-21:00 |

## 🛠️ Tecnologías

- Java (Swing para la interfaz)
- MongoDB con el driver oficial de Java 5.14.0 (incluido en `lib/`)
- Apache Ant + NetBeans para compilar

## 🚀 Cómo compilar y ejecutar

**Requisitos:**
- JDK 25 (la versión configurada en `javac.source`, dentro de `nbproject/project.properties`).
- MongoDB en ejecución en `mongodb://localhost:27017`.
- Opcionalmente, Apache Ant.

La aplicación usa la base de datos `gimnasio`. No necesitas crearla: MongoDB la crea al
guardar el primer registro. El repositorio no incluye datos de ejemplo.

**Con NetBeans:**
1. Abre la carpeta del proyecto (*File → Open Project*).
2. *Clean and Build* (`Shift + F11`) y luego *Run* (`F6`).

**Con Ant en la terminal** (desde la raíz del proyecto):

```bash
ant clean jar
java -jar dist/Aplicacion_Gimnasio.jar
```

**Datos de acceso (de práctica):** usuario `kyler`, contraseña `1234`.

## 🗂️ Estructura del proyecto

```
.
├── src/         código fuente y formularios (.form)
├── lib/         drivers de MongoDB (.jar)
├── nbproject/   configuración de NetBeans
├── manifest.mf  manifiesto del .jar
└── build.xml    script de Ant
```

## 🧩 Cómo está organizado el código

| Clase | Qué hace |
|---|---|
| `JavaApplication29` | Punto de entrada: abre el inicio de sesión. |
| `frmLogin` | Valida el usuario y la contraseña. |
| `MenuPrincipal` | Abre cada módulo. |
| `MenuClientes` | Gestión de clientes. |
| `MenuEntrenadores` | Gestión de entrenadores. |
| `MenuMembresias` | Gestión de membresías. |
| `MenuPlanesDeEntrenamiento` | Gestión de planes y sus ejercicios. |
| `MenuMaquinas` | Gestión de máquinas. |
| `MenuConsultas` | Consultas y resúmenes. |
| `ConexionMongoDB` | Conexión a la base de datos. |
| `ListasCombo` | Llena las listas de clientes y entrenadores. |

Colecciones usadas: `clientes`, `entrenadores`, `membresias`, `plan_entrenamientos` y `maquinas`.

## 🔒 Seguridad

El usuario y la contraseña están escritos directamente en el código, y la conexión a MongoDB
es local y sin autenticación. Sirve para practicar, pero no para una aplicación real.

## ⚠️ Limitaciones conocidas

- En membresías no se valida el precio, la duración ni el horario antes de guardar: se aceptan valores negativos.
- En los planes, las máquinas se escriben a mano y no se comprueba que existan.
- La ayuda de la consulta por tipo de membresía sugiere buscar *mensual*, que no es uno de los tipos disponibles.

## 👤 Autor

**Alexander Wilson** — [@alexanderwilson001](https://github.com/alexanderwilson001)

## 📄 Licencia

Distribuido bajo la licencia MIT. Consulta el archivo [`LICENSE`](LICENSE).
