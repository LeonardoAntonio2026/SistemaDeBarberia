package mx.edu.utez.barberia.controller.barbero;

import mx.edu.utez.barberia.config.ConnectionFactory;
import mx.edu.utez.barberia.controller.BaseServlet;
import mx.edu.utez.barberia.dao.BloqueoDao;
import mx.edu.utez.barberia.dao.HorarioDao;
import mx.edu.utez.barberia.dao.ServicioDao;
import mx.edu.utez.barberia.model.Horario;
import mx.edu.utez.barberia.util.Formatos;
import mx.edu.utez.barberia.util.Reloj;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** RF-24 Consultar mi horario laboral (solo lectura) y proximos bloqueos. */
@WebServlet("/barbero/horario")
public class MiHorarioServlet extends BaseServlet {

    @Override
    protected void get(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException, SQLException {
        long id = usuario(req).getId();
        try (Connection c = ConnectionFactory.getConnection()) {
            Map<Integer, Horario> porDia = new HashMap<>();
            new HorarioDao(c).deBarbero(id).forEach(h -> porDia.put(h.getDiaSemana(), h));
            List<Map<String, Object>> semana = new ArrayList<>();
            for (int d = 1; d <= 7; d++) {
                Map<String, Object> fila = new HashMap<>();
                fila.put("nombre", Formatos.diaSemana(d));
                fila.put("h", porDia.get(d));
                semana.add(fila);
            }
            req.setAttribute("semana", semana);
            req.setAttribute("sinHorario", porDia.isEmpty());
            req.setAttribute("bloqueos", new BloqueoDao(c).proximosDeBarbero(id, Reloj.hoy()));
            req.setAttribute("servicios", new ServicioDao(c).deBarbero(id));
        }
        vista(req, resp, "barbero/horario", "Mi horario");
    }
}
