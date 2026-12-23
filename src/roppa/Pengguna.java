package roppa;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public abstract class Pengguna {
    private int idPengguna;
    private String nama;
    private String username;
    private String passwordHash;
    private Peran peran;
    private boolean aktif;

    private static final List<Pengguna> AKUN_TERDAFTAR = new ArrayList<>();
    private static final Set<Integer> SESI_AKTIF = new HashSet<>();
    private static int urutanId = 0;

    protected Pengguna(String nama, String username, String password, Peran peran) {
        this.idPengguna = ++urutanId;
        this.nama = nama;
        this.username = username;
        this.passwordHash = hashPassword(password);
        this.peran = peran;
        this.aktif = true;
        AKUN_TERDAFTAR.add(this);
    }

    public boolean login(String username, String password) {
        if (!aktif || username == null || password == null) {
            return false;
        }
        if (!this.username.equals(username)) {
            return false;
        }
        if (!this.passwordHash.equalsIgnoreCase(hashPassword(password))) {
            return false;
        }
        SESI_AKTIF.add(idPengguna);
        return true;
    }

    public void logout() {
        SESI_AKTIF.remove(idPengguna);
    }

    public boolean sesiAktif() {
        return SESI_AKTIF.contains(idPengguna);
    }

    public static List<Pengguna> semuaAkun() {
        return new ArrayList<>(AKUN_TERDAFTAR);
    }

    public static String hashPassword(String teks) {
        if (teks == null) {
            throw new IllegalArgumentException("Teks kata sandi wajib diisi.");
        }
        try {
            byte[] b = MessageDigest.getInstance("SHA-256").digest(teks.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte x : b) {
                sb.append(String.format("%02x", x));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public int getIdPengguna() { return idPengguna; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public Peran getPeran() { return peran; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}