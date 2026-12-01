package cl.duoc.pataverde.dao;

import cl.duoc.pataverde.conexion.ConexionBD;
import cl.duoc.pataverde.model.Gato;
import cl.duoc.pataverde.model.Mascota;
import cl.duoc.pataverde.model.Perro;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;


public class MascotaDAOOracle implements MascotaDAO {

    private static final int ID_TIPO_PERRO = 1;
    private static final int ID_TIPO_GATO = 2;

    private static final String SQL_SELECT =
            "SELECT id, id_tipo, nombre, edad, peso, raza, vacunado, "
                    + "disponible_adopcion, vive_exterior FROM mascota ORDER BY id";

    private static final String SQL_INSERT =
            "INSERT INTO mascota (id_tipo, nombre, edad, peso, raza, vacunado, "
                    + "disponible_adopcion, vive_exterior) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE mascota SET id_tipo = ?, nombre = ?, edad = ?, peso = ?, raza = ?, "
                    + "vacunado = ?, disponible_adopcion = ?, vive_exterior = ? WHERE id = ?";

    private static final String SQL_DELETE = "DELETE FROM mascota WHERE id = ?";

    @Override
    public List<Mascota> obtenerTodos() throws PersistenciaException {
        List<Mascota> mascotas = new ArrayList<>();
        try (Connection con = abrirConexion();
             PreparedStatement ps = con.prepareStatement(SQL_SELECT);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                mascotas.add(mapear(rs));
            }
        } catch (SQLException | IllegalArgumentException e) {
            throw new PersistenciaException(
                    "No fue posible obtener las mascotas almacenadas.", e);
        }
        return mascotas;
    }

    @Override
    public void insertar(Mascota mascota) throws PersistenciaException {
        int idTipo = idTipoDe(mascota, "insertar la mascota");
        try (Connection con = abrirConexion();
             PreparedStatement ps = con.prepareStatement(SQL_INSERT)) {
            asignarParametros(ps, mascota, idTipo);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible insertar la mascota.", e);
        }
    }

    @Override
    public void actualizar(Mascota mascota) throws PersistenciaException {
        int idTipo = idTipoDe(mascota, "actualizar la mascota");
        try (Connection con = abrirConexion();
             PreparedStatement ps = con.prepareStatement(SQL_UPDATE)) {
            asignarParametros(ps, mascota, idTipo);
            ps.setInt(9, mascota.getId());
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException(
                        "No fue posible actualizar la mascota: no existe en la base de datos.");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible actualizar la mascota.", e);
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {
        try (Connection con = abrirConexion();
             PreparedStatement ps = con.prepareStatement(SQL_DELETE)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException(
                        "No fue posible eliminar la mascota: no existe en la base de datos.");
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible eliminar la mascota.", e);
        }
    }


    private Connection abrirConexion() throws PersistenciaException {
        try {
            return ConexionBD.getConnection();
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "No fue posible conectarse a la base de datos.", e);
        }
    }

    private int idTipoDe(Mascota mascota, String operacion) throws PersistenciaException {
        if (mascota instanceof Perro) {
            return ID_TIPO_PERRO;
        }
        if (mascota instanceof Gato) {
            return ID_TIPO_GATO;
        }
        throw new PersistenciaException("No fue posible " + operacion + ": tipo no válido.");
    }


    private void asignarParametros(PreparedStatement ps, Mascota mascota, int idTipo)
            throws SQLException {
        ps.setInt(1, idTipo);
        ps.setString(2, mascota.getNombre());
        ps.setInt(3, mascota.getEdad());
        ps.setDouble(4, mascota.getPeso());

        if (mascota instanceof Perro perro) {
            ps.setString(5, perro.getRaza());
            ps.setInt(6, perro.isVacunado() ? 1 : 0);
            ps.setInt(7, perro.isDisponibleAdopcion() ? 1 : 0);
            ps.setNull(8, Types.NUMERIC);
        } else if (mascota instanceof Gato gato) {
            ps.setNull(5, Types.VARCHAR);
            ps.setNull(6, Types.NUMERIC);
            ps.setNull(7, Types.NUMERIC);
            ps.setInt(8, gato.isViveExterior() ? 1 : 0);
        }
    }

    private Mascota mapear(ResultSet rs) throws SQLException {
        int idTipo = rs.getInt("id_tipo");
        Mascota mascota;
        if (idTipo == ID_TIPO_PERRO) {
            mascota = new Perro(
                    rs.getString("nombre"), rs.getInt("edad"), rs.getDouble("peso"),
                    rs.getString("raza"),
                    rs.getInt("vacunado") == 1,
                    rs.getInt("disponible_adopcion") == 1);
        } else if (idTipo == ID_TIPO_GATO) {
            mascota = new Gato(
                    rs.getString("nombre"), rs.getInt("edad"), rs.getDouble("peso"),
                    rs.getInt("vive_exterior") == 1);
        } else {
            throw new SQLException("Tipo de mascota desconocido: " + idTipo);
        }
        mascota.setId(rs.getInt("id"));
        return mascota;
    }
}