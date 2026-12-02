package mx.edu.utez.barberia.model;

import java.util.List;

/** Resultado paginado de una consulta. */
public class Pagina<T> {

    private final List<T> elementos;
    private final int numero;
    private final int tamano;
    private final long total;

    public Pagina(List<T> elementos, int numero, int tamano, long total) {
        this.elementos = elementos;
        this.numero = numero;
        this.tamano = tamano;
        this.total = total;
    }

    public List<T> getElementos() {
        return elementos;
    }

    public int getNumero() {
        return numero;
    }

    public long getTotal() {
        return total;
    }

    public int getTotalPaginas() {
        return (int) Math.max(1, (total + tamano - 1) / tamano);
    }

    public boolean isHayAnterior() {
        return numero > 1;
    }

    public boolean isHaySiguiente() {
        return numero < getTotalPaginas();
    }

    public boolean isVacia() {
        return elementos.isEmpty();
    }

    public int getDesde() {
        return total == 0 ? 0 : (numero - 1) * tamano + 1;
    }

    public int getHasta() {
        return (int) Math.min(total, (long) numero * tamano);
    }

    public static int offset(int numero, int tamano) {
        return (numero - 1) * tamano;
    }
}
