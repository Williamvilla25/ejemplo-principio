import java.util.*;

public class EjemploISPRepositorio {

    public static void main(String[] args) {
        // Mal diseño: expone guardar() aunque el repo no lo soporte
        RepositorioMonolitico<Usuario> repoMalo = new RepoSoloLecturaMalo<>();
        try {
            repoMalo.guardar(new Usuario("1", "Ana"));
        } catch (UnsupportedOperationException e) {
            System.out.println("Error mal diseño: " + e.getMessage());
        }

        // Buen diseño: cada servicio depende solo de la interfaz que necesita
        RepoUsuariosMemoria repo = new RepoUsuariosMemoria();
        ServicioRegistro registro = new ServicioRegistro(repo);
        ServicioConsulta consulta = new ServicioConsulta(repo);

        registro.registrar("1", "William");
        registro.registrar("2", "Juan Pablo");
        registro.registrar("3", "Alejandro");

        consulta.listar();
    }

    static class Usuario {
        private final String id;
        private final String nombre;

        public Usuario(String id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }

        @Override
        public String toString() {
            return id + " - " + nombre;
        }
    }

    // MAL DISEÑO (ISP): interfaz "gorda" que mezcla lectura, escritura, borrado y exportación
    interface RepositorioMonolitico<T> {
        void guardar(T entidad);
        Optional<T> buscarPorId(String id);
        List<T> buscarTodos();
        void eliminarPorId(String id);
        void exportarCsv(String ruta);
    }

    // Viola el ISP: obliga a implementar métodos que no aplica y lanza excepciones
    static class RepoSoloLecturaMalo<T> implements RepositorioMonolitico<T> {
        private final Map<String, T> datos = new HashMap<>();

        @Override public void guardar(T entidad) { throw new UnsupportedOperationException("No soporta guardar"); }
        @Override public Optional<T> buscarPorId(String id) { return Optional.ofNullable(datos.get(id)); }
        @Override public List<T> buscarTodos() { return new ArrayList<>(datos.values()); }
        @Override public void eliminarPorId(String id) { throw new UnsupportedOperationException("No soporta eliminar"); }
        @Override public void exportarCsv(String ruta) { throw new UnsupportedOperationException("No soporta CSV"); }
    }

    // BUEN DISEÑO (ISP): interfaces pequeñas y específicas según el rol del cliente
    interface RepoLectura<T, ID> {
        Optional<T> buscarPorId(ID id);
        List<T> buscarTodos();
    }

    interface RepoEscritura<T> {
        void guardar(T entidad);
    }

    interface RepoEliminacion<ID> {
        void eliminarPorId(ID id);
    }

    // Cumple el ISP: implementa solo los contratos que realmente soporta
    static class RepoUsuariosMemoria implements RepoLectura<Usuario, String>, RepoEscritura<Usuario>, RepoEliminacion<String> {
        private final Map<String, Usuario> datos = new HashMap<>();

        @Override public Optional<Usuario> buscarPorId(String id) { return Optional.ofNullable(datos.get(id)); }
        @Override public List<Usuario> buscarTodos() { return new ArrayList<>(datos.values()); }
        @Override public void guardar(Usuario entidad) { datos.put(entidad.id, entidad); }
        @Override public void eliminarPorId(String id) { datos.remove(id); }
    }

    // Cliente de solo lectura: no ve ni depende de métodos de escritura o borrado
    static class ServicioConsulta {
        private final RepoLectura<Usuario, String> repo;

        public ServicioConsulta(RepoLectura<Usuario, String> repo) {
            this.repo = repo;
        }

        public void listar() {
            System.out.println("Usuarios: " + repo.buscarTodos());
        }
    }

    // Cliente de solo escritura: enfocado únicamente en registrar datos
    static class ServicioRegistro {
        private final RepoEscritura<Usuario> repo;

        public ServicioRegistro(RepoEscritura<Usuario> repo) {
            this.repo = repo;
        }

        public void registrar(String id, String nombre) {
            repo.guardar(new Usuario(id, nombre));
        }
    }
}