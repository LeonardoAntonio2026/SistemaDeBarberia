package mx.edu.utez.barberia.model;

import mx.edu.utez.barberia.config.AppConfig;
import mx.edu.utez.barberia.util.Formatos;
import mx.edu.utez.barberia.util.Reloj;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;

public class Cita implements Serializable {

    private long id;
    private long clienteId;
    private String clienteNombre;
    private String clienteTelefono;
    private String clienteCorreo;
    private long barberoId;
    private String barberoNombre;
    private long servicioId;
    private String servicioNombre;
    private LocalDateTime inicio;
    private LocalDateTime fin;
    private EstadoCita estado;
    private String motivoCancelacion;
    private String canceladaPor;
    private String motivoReasignacion;
    private String barberoAnteriorNombre;

    // ---------- reglas de negocio derivadas ----------

    /** RF-06 / RF-07: confirmada y con la anticipacion minima. */
    public boolean isModificablePorCliente() {
        return estado == EstadoCita.CONFIRMADA
                && Duration.between(Reloj.ahora(), inicio).toMinutes() >= AppConfig.horasAnticipacion() * 60L;
    }

    public boolean isConfirmada() {
        return estado == EstadoCita.CONFIRMADA;
    }

    /** "Proxima" para el cliente: confirmada y todavia no termina (como en el prototipo). */
    public boolean isProxima() {
        return estado == EstadoCita.CONFIRMADA && fin.isAfter(Reloj.ahora());
    }

    public String getFechaCorta() {
        return Formatos.fechaCorta(inicio.toLocalDate());
    }

    public String getDia() {
        return String.format("%02d", inicio.getDayOfMonth());
    }

    public String getMesCorto() {
        return Formatos.MESES_CORTO[inicio.getMonthValue() - 1].toUpperCase();
    }

    public int getAnio() {
        return inicio.getYear();
    }

    public boolean isFutura() {
        return inicio.isAfter(Reloj.ahora());
    }

    public boolean isYaInicio() {
        return !inicio.isAfter(Reloj.ahora());
    }

    public boolean isReasignada() {
        return barberoAnteriorNombre != null;
    }

    public int getDuracionMin() {
        return (int) Duration.between(inicio, fin).toMinutes();
    }

    public String getFechaTexto() {
        return Formatos.fechaCorta(inicio.toLocalDate());
    }

    public String getFechaLarga() {
        return Formatos.fechaLarga(inicio.toLocalDate());
    }

    public String getFechaIso() {
        return inicio.toLocalDate().toString();
    }

    public String getHoraTexto() {
        return Formatos.hora(inicio);
    }

    public String getHoraFinTexto() {
        return Formatos.hora(fin);
    }

    public String getCanceladaPorTexto() {
        if (canceladaPor == null) {
            return "";
        }
        Rol r = Rol.desde(canceladaPor);
        return r == null ? canceladaPor : r.getEtiqueta();
    }

    // ---------- getters / setters ----------

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getClienteId() {
        return clienteId;
    }

    public void setClienteId(long clienteId) {
        this.clienteId = clienteId;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public String getClienteTelefono() {
        return clienteTelefono;
    }

    public void setClienteTelefono(String clienteTelefono) {
        this.clienteTelefono = clienteTelefono;
    }

    public String getClienteCorreo() {
        return clienteCorreo;
    }

    public void setClienteCorreo(String clienteCorreo) {
        this.clienteCorreo = clienteCorreo;
    }

    public long getBarberoId() {
        return barberoId;
    }

    public void setBarberoId(long barberoId) {
        this.barberoId = barberoId;
    }

    public String getBarberoNombre() {
        return barberoNombre;
    }

    public void setBarberoNombre(String barberoNombre) {
        this.barberoNombre = barberoNombre;
    }

    public long getServicioId() {
        return servicioId;
    }

    public void setServicioId(long servicioId) {
        this.servicioId = servicioId;
    }

    public String getServicioNombre() {
        return servicioNombre;
    }

    public void setServicioNombre(String servicioNombre) {
        this.servicioNombre = servicioNombre;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public void setInicio(LocalDateTime inicio) {
        this.inicio = inicio;
    }

    public LocalDateTime getFin() {
        return fin;
    }

    public void setFin(LocalDateTime fin) {
        this.fin = fin;
    }

    public EstadoCita getEstado() {
        return estado;
    }

    public void setEstado(EstadoCita estado) {
        this.estado = estado;
    }

    public String getMotivoCancelacion() {
        return motivoCancelacion;
    }

    public void setMotivoCancelacion(String motivoCancelacion) {
        this.motivoCancelacion = motivoCancelacion;
    }

    public String getCanceladaPor() {
        return canceladaPor;
    }

    public void setCanceladaPor(String canceladaPor) {
        this.canceladaPor = canceladaPor;
    }

    public String getMotivoReasignacion() {
        return motivoReasignacion;
    }

    public void setMotivoReasignacion(String motivoReasignacion) {
        this.motivoReasignacion = motivoReasignacion;
    }

    public String getBarberoAnteriorNombre() {
        return barberoAnteriorNombre;
    }

    public void setBarberoAnteriorNombre(String barberoAnteriorNombre) {
        this.barberoAnteriorNombre = barberoAnteriorNombre;
    }
}
