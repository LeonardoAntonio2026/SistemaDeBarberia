package mx.edu.utez.barberia.model;

import mx.edu.utez.barberia.util.Formatos;

import java.io.Serializable;
import java.math.BigDecimal;

public class Servicio implements Serializable {

    private long id;
    private String nombre;
    private int duracionMin;
    private BigDecimal precio;
    private String descripcion;
    private boolean activo;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public int getDuracionMin() {
        return duracionMin;
    }

    public void setDuracionMin(int duracionMin) {
        this.duracionMin = duracionMin;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public String getPrecioTexto() {
        return Formatos.dinero(precio);
    }

    public String getPrecioPlano() {
        return precio == null ? "" : precio.toPlainString();
    }
}
