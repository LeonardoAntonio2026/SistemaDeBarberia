package mx.edu.utez.barberia.controller.admin;

import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.CitaDao;
import mx.edu.utez.barberia.dao.HorarioDao;
import mx.edu.utez.barberia.dao.ServicioDao;
import mx.edu.utez.barberia.dao.UsuarioDao;
import mx.edu.utez.barberia.model.Cita;
import mx.edu.utez.barberia.model.Horario;
import mx.edu.utez.barberia.model.Rol;
import mx.edu.utez.barberia.model.Usuario;
import mx.edu.utez.barberia.util.Flash;
import mx.edu.utez.barberia.util.Formatos;
import mx.edu.utez.barberia.util.Reloj;
import mx.edu.utez.barberia.util.Validacion;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** RF-15 Horario laboral y RF-16 servicios de cada barbero (una sola pantalla, como el prototipo). */
@WebServlet("/admin/horarios")
public class HorariosServlet extends BaseServlet {

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        try (Connection c = ConnectionFactory.getConnection()) {
            cargarVista(req, c, Validacion.aLong(req.getParameter("b")));
        }
        vista(req, resp, "admin/horarios", "Horarios");
    }

    @Override
    protected void post(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        Long id = Validacion.aLong(req.getParameter("b"));
        try (Connection c = ConnectionFactory.getConnection()) {
            Usuario b = id == null ? null : new UsuarioDao(c).buscarPorId(id);
            if (b == null || b.getRol() != Rol.BARBERO) {
                Flash.error(req, "Selecciona un barbero.");
                redirigir(req, resp, "/admin/horarios");
                return;
            }
            Set<Integer> dias = new TreeSet<>();
            String[] valores = req.getParameterValues("dia");
            if (valores != null) {
                for (String v : valores) {
                    if (v.matches("[1-7]")) {
                        dias.add(Integer.parseInt(v));
                    }
                }
            }
            Set<Long> servicios = new LinkedHashSet<>();
            String[] svc = req.getParameterValues("svc");
            if (svc != null) {
                for (String v : svc) {
                    Long s = Validacion.aLong(v);
                    if (s != null) {
                        servicios.add(s);
                    }
                }
            }
            String e = Validacion.texto(req, "entrada");
            String s = Validacion.texto(req, "salida");
            String di = Validacion.texto(req, "descansoIni");
            String df = Validacion.texto(req, "descansoFin");
            Integer entrada = Formatos.aMinutos(e);
            Integer salida = Formatos.aMinutos(s);
            Integer dIni = Formatos.aMinutos(di);
            Integer dFin = Formatos.aMinutos(df);

            String error = null;
            if (dias.isEmpty()) {
                error = "Selecciona al menos un día laboral.";
            } else if (entrada == null || salida == null) {
                error = "Captura la hora de entrada y de salida.";
            } else if (salida <= entrada) {
                error = "La hora de salida debe ser posterior a la de entrada.";
            } else if ((di.isEmpty()) != (df.isEmpty()) || (!di.isEmpty() && (dIni == null || dFin == null))) {
                error = "Captura inicio y fin del descanso, o deja ambos vacíos.";
            } else if (dIni != null && dFin <= dIni) {
                error = "El fin del descanso debe ser posterior al inicio.";
            } else if (dIni != null && (dIni < entrada || dFin > salida)) {
                error = "El descanso debe estar dentro del horario laboral.";
            }
            if (error != null) {
                req.setAttribute("error", error);
                Map<String, Object> form = new HashMap<>();
                form.put("dias", dias);
                form.put("entrada", e);
                form.put("salida", s);
                form.put("descansoIni", di);
                form.put("descansoFin", df);
                form.put("servicios", servicios);
                req.setAttribute("form", form);
                cargarVista(req, c, id);
                vista(req, resp, "admin/horarios", "Horarios");
                return;
            }
            List<Horario> nuevos = new ArrayList<>();
            for (int d : dias) {
                Horario h = new Horario();
                h.setBarberoId(id);
                h.setDiaSemana(d);
                h.setHoraEntrada(entrada);
                h.setHoraSalida(salida);
                h.setDescansoInicio(dIni);
                h.setDescansoFin(dFin);
                nuevos.add(h);
            }
            c.setAutoCommit(false);
            try {
                new HorarioDao(c).reemplazar(id, nuevos);
                new ServicioDao(c).asignarABarbero(id, servicios);
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
            // Los cambios no afectan citas ya agendadas, pero se avisa cuales quedaron fuera
            Map<Integer, Horario> porDia = nuevos.stream().collect(Collectors.toMap(Horario::getDiaSemana, x -> x));
            List<Cita> fuera = new ArrayList<>();
            for (Cita cita : new CitaDao(c).futurasConfirmadasDeBarbero(id, Reloj.ahora())) {
                Horario h = porDia.get(cita.getInicio().getDayOfWeek().getValue());
                int a = cita.getInicio().getHour() * 60 + cita.getInicio().getMinute();
                if (h == null || !h.admite(a, a + cita.getDuracionMin())) {
                    fuera.add(cita);
                }
            }
            if (fuera.isEmpty()) {
                Flash.ok(req, "El horario fue guardado correctamente");
            } else {
                Flash.aviso(req, "El horario fue guardado. " + fuera.size() + " cita(s) quedaron fuera del nuevo horario: "
                        + "se conservan, pero revisa si conviene reasignarlas o cancelarlas.", Flash.deCitas(fuera, 10));
            }
        }
        redirigir(req, resp, "/admin/horarios?b=" + id);
    }

    private void cargarVista(HttpServletRequest req, Connection c, Long seleccionado) throws SQLException {
        List<Usuario> barberos = new UsuarioDao(c).listarBarberos(false);
        Map<Long, List<Horario>> horarios = new HashMap<>();
        for (Horario h : new HorarioDao(c).deBarberos(barberos.stream().map(Usuario::getId).collect(Collectors.toList()))) {
            horarios.computeIfAbsent(h.getBarberoId(), k -> new ArrayList<>()).add(h);
        }
        Map<Long, String> resumen = new HashMap<>();
        for (Usuario b : barberos) {
            List<Horario> hs = horarios.get(b.getId());
            resumen.put(b.getId(), (hs == null ? "Sin horario" : hs.get(0).getEntradaTexto() + " – " + hs.get(0).getSalidaTexto())
                    + (b.isActivo() ? "" : " · Inactivo"));
        }
        req.setAttribute("barberos", barberos);
        req.setAttribute("resumen", resumen);
        Usuario sel = barberos.stream().filter(b -> seleccionado != null && b.getId() == seleccionado).findFirst()
                .orElse(barberos.isEmpty() ? null : barberos.get(0));
        req.setAttribute("sel", sel);
        if (sel == null) {
            return;
        }
        ServicioDao servicios = new ServicioDao(c);
        List<Horario> hs = horarios.getOrDefault(sel.getId(), List.of());
        Set<Long> asignados = servicios.idsDeBarbero(sel.getId());
        req.setAttribute("servicios", servicios.listarTodos());
        req.setAttribute("tieneHorario", !hs.isEmpty());
        req.setAttribute("sinConfigurar", hs.isEmpty() || asignados.isEmpty());
        if (req.getAttribute("form") == null) {
            Horario base = hs.isEmpty() ? null : hs.get(0);
            Map<String, Object> form = new HashMap<>();
            form.put("dias", hs.stream().map(Horario::getDiaSemana).collect(Collectors.toSet()));
            form.put("entrada", base == null ? "" : base.getEntradaTexto());
            form.put("salida", base == null ? "" : base.getSalidaTexto());
            form.put("descansoIni", base == null ? "" : base.getDescansoInicioTexto());
            form.put("descansoFin", base == null ? "" : base.getDescansoFinTexto());
            form.put("servicios", asignados);
            req.setAttribute("form", form);
        }
        // Semana: lunes a domingo
        Map<Integer, Horario> porDia = hs.stream().collect(Collectors.toMap(Horario::getDiaSemana, x -> x));
        List<Map<String, Object>> semana = new ArrayList<>();
        for (int d = 1; d <= 7; d++) {
            Map<String, Object> fila = new HashMap<>();
            fila.put("numero", d);
            fila.put("corto", Formatos.diaCorto(d));
            fila.put("h", porDia.get(d));
            semana.add(fila);
        }
        req.setAttribute("semana", semana);
        Horario conDescanso = hs.stream().filter(Horario::isTieneDescanso).findFirst().orElse(null);
        req.setAttribute("descansoTexto", conDescanso == null ? null
                : conDescanso.getDescansoInicioTexto() + " – " + conDescanso.getDescansoFinTexto());
    }
}
