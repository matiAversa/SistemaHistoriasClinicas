package com.example.SistemaHistoriasClinicas.Soporte;

import com.example.SistemaHistoriasClinicas.Alertas.AlertClass;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Alert;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Base de los tests de pantallas: carga los FXML reales con los controladores de
 * Spring, permite tocar botones y campos, y captura las alertas en lugar de
 * mostrarlas (un diálogo modal bloquearía el test).
 */
public abstract class PruebaDeVista extends PruebaConBaseDeDatos {

    public record Alerta(Alert.AlertType tipo, String titulo, String mensaje) {
    }

    @Autowired
    protected ApplicationContext applicationContext;

    protected final List<Alerta> alertas = Collections.synchronizedList(new ArrayList<>());

    private final List<Stage> ventanas = new ArrayList<>();

    @BeforeEach
    void prepararVista() {
        Fx.asumirDisponible();
        alertas.clear();
        AlertClass.setMostrador((tipo, titulo, mensaje) -> alertas.add(new Alerta(tipo, titulo, mensaje)));
    }

    @AfterEach
    void cerrarVentanas() {
        AlertClass.restaurarMostradorPorDefecto();
        if (!ventanas.isEmpty()) {
            Fx.ejecutar(() -> ventanas.forEach(Stage::close));
            ventanas.clear();
        }
    }

    /** Abre una vista en una ventana nueva, como lo hace la aplicación. */
    protected <C> Stage abrir(String vista, Class<C> tipoControlador, Consumer<C> preparar) {
        Stage ventana = Fx.obtener(() -> {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/Vistas/" + vista + ".fxml"));
            loader.setControllerFactory(applicationContext::getBean);
            Parent raiz = loader.load();
            preparar.accept(tipoControlador.cast(loader.getController()));
            Stage nueva = new Stage();
            nueva.setScene(new Scene(raiz));
            nueva.show();
            return nueva;
        });
        ventanas.add(ventana);
        return ventana;
    }

    protected Stage abrir(String vista) {
        return abrir(vista, Object.class, controlador -> {
        });
    }

    protected String titulo(Stage ventana) {
        return Fx.obtener(ventana::getTitle);
    }

    @SuppressWarnings("unchecked")
    protected <T extends Node> T nodo(Stage ventana, String id) {
        return Fx.obtener(() -> {
            Node encontrado = ventana.getScene().getRoot().lookup("#" + id);
            if (encontrado == null) {
                throw new AssertionError("No se encontró el nodo #" + id + " en la pantalla " + ventana.getTitle());
            }
            return (T) encontrado;
        });
    }

    protected String texto(Stage ventana, String id) {
        Node nodo = nodo(ventana, id);
        return Fx.obtener(() -> {
            if (nodo instanceof TextInputControl campo) {
                return campo.getText();
            }
            if (nodo instanceof javafx.scene.control.Labeled etiqueta) {
                return etiqueta.getText();
            }
            throw new AssertionError("#" + id + " no tiene texto");
        });
    }

    protected void escribir(Stage ventana, String id, String texto) {
        TextInputControl campo = nodo(ventana, id);
        Fx.ejecutar(() -> campo.setText(texto));
    }

    /** Presiona el botón con ese texto en la pantalla que muestra la ventana. */
    protected void clic(Stage ventana, String textoBoton) {
        Fx.ejecutar(() -> {
            Parent raiz = ventana.getScene().getRoot();
            raiz.applyCss();
            raiz.layout();
            ButtonBase boton = buscarBoton(raiz, textoBoton)
                    .orElseThrow(() -> new AssertionError("No hay un botón \"" + textoBoton + "\" en " + ventana.getTitle()));
            boton.fire();
        });
    }

    protected boolean botonDeshabilitado(Stage ventana, String id) {
        ButtonBase boton = nodo(ventana, id);
        return Fx.obtener(boton::isDisabled);
    }

    /** Hace clic sobre la fila de una lista que muestra el texto indicado. */
    protected void clicEnFila(Stage ventana, String idLista, String textoFila) {
        ListView<?> lista = nodo(ventana, idLista);
        Fx.ejecutar(() -> {
            lista.applyCss();
            lista.layout();
            ListCell<?> celda = lista.lookupAll(".list-cell").stream()
                    .filter(nodo -> nodo instanceof ListCell<?>)
                    .map(nodo -> (ListCell<?>) nodo)
                    .filter(c -> !c.isEmpty() && textoFila.equals(c.getText()))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("No hay una fila \"" + textoFila + "\""));
            celda.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, MouseButton.PRIMARY, 1,
                    false, false, false, false, true, false, false, false, false, true, null));
        });
    }

    /** Textos que muestran las filas de una lista, en orden. */
    protected List<String> filas(Stage ventana, String idLista) {
        ListView<?> lista = nodo(ventana, idLista);
        return Fx.obtener(() -> {
            lista.applyCss();
            lista.layout();
            List<String> textos = new ArrayList<>();
            for (int i = 0; i < lista.getItems().size(); i++) {
                int indice = i;
                lista.lookupAll(".list-cell").stream()
                        .filter(nodo -> nodo instanceof ListCell<?> celda && celda.getIndex() == indice && !celda.isEmpty())
                        .map(nodo -> (ListCell<?>) nodo)
                        .findFirst()
                        .ifPresent(celda -> textos.add(textoDeCelda(celda)));
            }
            return textos;
        });
    }

    protected Alerta ultimaAlerta() {
        synchronized (alertas) {
            if (alertas.isEmpty()) {
                throw new AssertionError("No se mostró ninguna alerta");
            }
            return alertas.get(alertas.size() - 1);
        }
    }

    protected Alerta primeraAlerta() {
        synchronized (alertas) {
            if (alertas.isEmpty()) {
                throw new AssertionError("No se mostró ninguna alerta");
            }
            return alertas.get(0);
        }
    }

    private static String textoDeCelda(ListCell<?> celda) {
        if (celda.getText() != null) {
            return celda.getText();
        }
        if (celda.getGraphic() instanceof Parent grafico) {
            for (Node hijo : grafico.getChildrenUnmodifiable()) {
                if (hijo instanceof javafx.scene.control.Label etiqueta) {
                    return etiqueta.getText();
                }
            }
        }
        return "";
    }

    /** Indica si hay un botón o link con ese texto en la pantalla. */
    protected boolean hayBoton(Stage ventana, String texto) {
        return Fx.obtener(() -> {
            Parent raiz = ventana.getScene().getRoot();
            raiz.applyCss();
            raiz.layout();
            return buscarBoton(raiz, texto).isPresent();
        });
    }

    /** Espera una alerta que se muestra en segundo plano (por ejemplo al abrir un archivo). */
    protected Alerta esperarAlerta() throws InterruptedException {
        long limite = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < limite) {
            synchronized (alertas) {
                if (!alertas.isEmpty()) {
                    return alertas.get(alertas.size() - 1);
                }
            }
            Thread.sleep(50);
        }
        throw new AssertionError("No se mostró ninguna alerta");
    }

    private static Optional<ButtonBase> buscarBoton(Node nodo, String texto) {
        if (nodo instanceof ButtonBase boton && texto.equals(boton.getText()) && boton.isVisible()) {
            return Optional.of(boton);
        }
        if (nodo instanceof Parent padre) {
            for (Node hijo : padre.getChildrenUnmodifiable()) {
                Optional<ButtonBase> encontrado = buscarBoton(hijo, texto);
                if (encontrado.isPresent()) {
                    return encontrado;
                }
            }
        }
        return Optional.empty();
    }
}
