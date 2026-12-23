package roppa.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import roppa.Pengguna;
import roppa.Peran;

public class PenggunaDao {

    public record HasilLogin(
        boolean sukses,
        int idPengguna,
        String nama,
        String username,
        Peran peran,
        String pesan
    ) {
        public static HasilLogin gagal(String pesan) {
            return new HasilLogin(false, 0, "", "", null, pesan);
        }
    }

    public record PenggunaRow(
        int idPengguna,
        String nama,
        String username,
        Peran peran,
        boolean aktif
    ) {}

    public HasilLogin autentikasi(String username, String passwordPlain) {
        String cleanUser = username == null ? "" : username.trim();
        String cleanPass = passwordPlain == null ? "" : passwordPlain;
        if (cleanUser.isEmpty() || cleanPass.isEmpty()) {
            return HasilLogin.gagal("Username dan kata sandi wajib diisi.");
        }

        String sql = """
            SELECT idPengguna, nama, username, passwordHash, peran, aktif
            FROM pengguna
            WHERE username = ?
            LIMIT 1
            """;

        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, cleanUser);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return HasilLogin.gagal("Akun tidak ditemukan.");
                }

                boolean aktif = rs.getBoolean("aktif");
                if (!aktif) {
                    return HasilLogin.gagal("Akun tidak aktif. Hubungi Owner.");
                }

                String storedHash = rs.getString("passwordHash");
                String inputHash = Pengguna.hashPassword(cleanPass);
                if (storedHash == null || !storedHash.equalsIgnoreCase(inputHash)) {
                    return HasilLogin.gagal("Username atau kata sandi salah.");
                }

                Peran peran = parsePeran(rs.getString("peran"));
                if (peran == null) {
                    return HasilLogin.gagal("Peran akun tidak valid di database.");
                }

                return new HasilLogin(
                    true,
                    rs.getInt("idPengguna"),
                    rs.getString("nama"),
                    rs.getString("username"),
                    peran,
                    "Login berhasil."
                );
            }
        } catch (SQLException e) {
            return HasilLogin.gagal("Gagal terhubung ke roppa_db: " + e.getMessage());
        }
    }

    public Optional<Peran> cariPeran(String username) {
        String sql = "SELECT peran FROM pengguna WHERE username = ? LIMIT 1";
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.ofNullable(parsePeran(rs.getString("peran")));
                }
            }
        } catch (SQLException ignored) {
        }
        return Optional.empty();
    }

    public List<PenggunaRow> ambilSemuaPengguna() throws SQLException {
        String sql = """
            SELECT idPengguna, nama, username, peran, aktif
            FROM pengguna
            ORDER BY idPengguna ASC
            """;
        List<PenggunaRow> hasil = new ArrayList<>();
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Peran peran = parsePeran(rs.getString("peran"));
                if (peran == null) continue;
                hasil.add(new PenggunaRow(
                    rs.getInt("idPengguna"),
                    rs.getString("nama"),
                    rs.getString("username"),
                    peran,
                    rs.getBoolean("aktif")
                ));
            }
        }
        return hasil;
    }

    public int tambahPengguna(String nama, String username, String passwordPlain, Peran peran, boolean aktif)
            throws SQLException {
        if (nama == null || nama.isBlank()) {
            throw new SQLException("Nama pengguna wajib diisi.");
        }
        if (username == null || username.isBlank()) {
            throw new SQLException("Username wajib diisi.");
        }
        if (passwordPlain == null || passwordPlain.length() < 4) {
            throw new SQLException("Kata sandi minimal 4 karakter.");
        }
        if (peran == null) {
            throw new SQLException("Peran wajib dipilih.");
        }

        String hash = Pengguna.hashPassword(passwordPlain);
        String sql = """
            INSERT INTO pengguna (nama, username, passwordHash, peran, aktif)
            VALUES (?, ?, ?, ?, ?)
            """;
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nama.trim());
            ps.setString(2, username.trim());
            ps.setString(3, hash);
            ps.setString(4, peran.name());
            ps.setInt(5, aktif ? 1 : 0);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public void ubahPeranDanStatus(int idPengguna, Peran peran, boolean aktif) throws SQLException {
        if (peran == null) {
            throw new SQLException("Peran wajib dipilih.");
        }
        String sql = "UPDATE pengguna SET peran = ?, aktif = ? WHERE idPengguna = ?";
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, peran.name());
            ps.setInt(2, aktif ? 1 : 0);
            ps.setInt(3, idPengguna);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Pengguna #" + idPengguna + " tidak ditemukan.");
            }
        }
    }

    public void hapusPengguna(int idPengguna, int idPenggunaAktif) throws SQLException {
        if (idPengguna == idPenggunaAktif) {
            throw new SQLException("Akun yang sedang aktif tidak dapat dihapus.");
        }
        String sql = "DELETE FROM pengguna WHERE idPengguna = ?";
        try (Connection conn = DbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPengguna);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Pengguna #" + idPengguna + " tidak ditemukan.");
            }
        }
    }

    private Peran parsePeran(String raw) {
        if (raw == null) return null;
        try {
            return Peran.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}