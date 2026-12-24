package roppa.ui;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import roppa.KategoriProduk;
import roppa.Peran;
import roppa.StatusPesanan;
import roppa.db.LaporanDao;
import roppa.db.PenggunaDao;
import roppa.db.PesananDao;
import roppa.db.ProdukDao;

public class DashboardView {

    public record AntreanRow(
            int idPesanan,
            String nomorPesanan,
            String waktuMasuk,
            int jumlahJenisItem,
            String rincianSingkat,
            long totalHarga,
            StatusPesanan status,
            int idKasir,
            Integer idBarista) {
    }

    public record KeranjangItem(
            ProdukDao.ProdukItem produk,
            int jumlah,
            String catatan) {
        long subtotal() {
            return produk.harga() * jumlah;
        }
    }

    private record SesiPengguna(int idPengguna, String nama, String username, Peran peran) {
    }

    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private DashboardView() {
    }

    public static Scene buildScene(PenggunaDao.HasilLogin hasilLogin, Runnable onLogout, Scene fallbackScene) {
        SesiPengguna sesi = resolveSesi(hasilLogin);

        BorderPane root = new BorderPane();
        root.getStyleClass().add("dash-root");

        VBox contentArea = new VBox(18);
        contentArea.setPadding(new Insets(16, 22, 16, 22));

        HBox hero = buildHeroBanner(sesi.peran());
        VBox pageHost = new VBox(18);
        VBox.setVgrow(pageHost, Priority.ALWAYS);

        contentArea.getChildren().addAll(hero, pageHost);

        ScrollPane centerScroll = new ScrollPane(contentArea);
        centerScroll.setFitToWidth(true);
        centerScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        centerScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        centerScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        VBox sidebar = buildSidebar(sesi, pageHost, onLogout);
        sidebar.prefHeightProperty().bind(root.heightProperty());
        sidebar.maxHeightProperty().bind(root.heightProperty());
        root.setLeft(sidebar);
        root.setCenter(centerScroll);

        switch (sesi.peran()) {
            case OWNER -> showOwnerPantau(pageHost, sesi);
            case KASIR -> showKasirInput(pageHost, sesi);
            case BARISTA -> showBaristaAntrean(pageHost, sesi);
        }

        Scene scene = new Scene(root, 1280, 820);
        URL cssUrl = DashboardView.class.getResource("dashboard.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        return scene;
    }

    private static SesiPengguna resolveSesi(PenggunaDao.HasilLogin hasilLogin) {
        if (hasilLogin == null || !hasilLogin.sukses() || hasilLogin.peran() == null) {
            throw new IllegalStateException("Sesi login tidak valid.");
        }
        String display = (hasilLogin.nama() != null && !hasilLogin.nama().isBlank())
                ? hasilLogin.nama()
                : hasilLogin.username();
        return new SesiPengguna(hasilLogin.idPengguna(), display, hasilLogin.username(), hasilLogin.peran());
    }

    private static VBox buildSidebar(SesiPengguna sesi, VBox pageHost, Runnable onLogout) {
        Image logoImage = new Image(
                DashboardView.class.getResourceAsStream("logo-roppa.png"));

        ImageView logoView = new ImageView(logoImage);
        logoView.setFitWidth(65);
        logoView.setFitHeight(65);
        logoView.setPreserveRatio(true);

        Label brand = new Label("ROPPA");
        brand.getStyleClass().add("sidebar-brand");

        HBox brandHeader = new HBox(10, logoView, brand);
        brandHeader.setAlignment(Pos.CENTER_LEFT);

        Label sub = new Label("Lombok 21 · Order & Queue");
        sub.getStyleClass().add("sidebar-sub");
        VBox brandBox = new VBox(5, brandHeader, sub);

        VBox navList = new VBox(8);
        navList.setPadding(new Insets(20, 0, 0, 0));

        List<Button> buttons = new ArrayList<>();
        switch (sesi.peran()) {
            case OWNER -> {
                Button b1 = navBtn("Pantau Pesanan Berjalan", true);
                Button b2 = navBtn("Riwayat & Ringkasan Penjualan", false);
                Button b3 = navBtn("Kelola Data Produk", false);
                Button b4 = navBtn("Kelola Akun Pengguna", false);
                b1.setOnAction(e -> {
                    setActive(buttons, b1);
                    showOwnerPantau(pageHost, sesi);
                });
                b2.setOnAction(e -> {
                    setActive(buttons, b2);
                    showOwnerRiwayat(pageHost);
                });
                b3.setOnAction(e -> {
                    setActive(buttons, b3);
                    showOwnerProduk(pageHost);
                });
                b4.setOnAction(e -> {
                    setActive(buttons, b4);
                    showOwnerAkun(pageHost, sesi);
                });
                buttons.addAll(List.of(b1, b2, b3, b4));
            }
            case KASIR -> {
                Button b1 = navBtn("Input Pesanan", true);
                Button b2 = navBtn("Pantau Status Pesanan", false);
                b1.setOnAction(e -> {
                    setActive(buttons, b1);
                    showKasirInput(pageHost, sesi);
                });
                b2.setOnAction(e -> {
                    setActive(buttons, b2);
                    showKasirPantau(pageHost, sesi);
                });
                buttons.addAll(List.of(b1, b2));
            }
            case BARISTA -> {
                Button b1 = navBtn("Antrean Produksi", true);
                Button b2 = navBtn("Riwayat Perubahan Status", false);
                b1.setOnAction(e -> {
                    setActive(buttons, b1);
                    showBaristaAntrean(pageHost, sesi);
                });
                b2.setOnAction(e -> {
                    setActive(buttons, b2);
                    showBaristaRiwayat(pageHost);
                });
                buttons.addAll(List.of(b1, b2));
            }
        }
        navList.getChildren().setAll(buttons);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label aktif = new Label("● " + sesi.nama() + " · aktif");
        aktif.getStyleClass().add("sidebar-status");

        Button logout = new Button("→  Logout");
        logout.getStyleClass().add("sidebar-logout");
        logout.setMaxWidth(Double.MAX_VALUE);
        logout.setOnAction(e -> {
            if (onLogout != null)
                onLogout.run();
        });

        logout.setMinHeight(40);
        logout.setPrefHeight(42);
        aktif.setMinHeight(28);
        aktif.setMinHeight(Region.USE_PREF_SIZE);
        logout.setMinHeight(Region.USE_PREF_SIZE);
        VBox bottomBox = new VBox(8, aktif, logout);
        bottomBox.setMinHeight(Region.USE_PREF_SIZE);
        bottomBox.setPadding(new Insets(10, 0, 14, 0));

        VBox sidebar = new VBox(12, brandBox, navList, spacer, bottomBox);
        sidebar.setMinWidth(240);
        sidebar.setPrefWidth(240);
        sidebar.setMaxWidth(240);
        sidebar.setMinHeight(0);
        sidebar.setMaxHeight(Double.MAX_VALUE);
        sidebar.getStyleClass().add("sidebar");
        return sidebar;
    }

    private static Button navBtn(String text, boolean active) {
        Button b = new Button(text);
        b.getStyleClass().add("nav-btn");
        if (active)
            b.getStyleClass().add("nav-btn-active");
        b.setMaxWidth(Double.MAX_VALUE);
        return b;
    }

    private static void setActive(List<Button> buttons, Button active) {
        for (Button b : buttons)
            b.getStyleClass().remove("nav-btn-active");
        active.getStyleClass().add("nav-btn-active");
    }

    private static HBox buildHeroBanner(Peran peran) {
        String titleText = switch (peran) {
            case OWNER -> "Dashboard Owner";
            case KASIR -> "Dashboard Kasir";
            case BARISTA -> "Dashboard Barista";
        };
        Label title = new Label(titleText);
        title.getStyleClass().add("hero-title");
        Label sub = new Label("Sistem Pengelolaan Pesanan Roppa");
        sub.getStyleClass().add("hero-sub");
        VBox left = new VBox(2, title, sub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label pill = new Label(peran.name());
        pill.getStyleClass().add("role-pill");

        HBox hero = new HBox(12, left, spacer, pill);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.getStyleClass().add("hero-banner");
        return hero;
    }

    // ================= OWNER =================

    private static void showOwnerPantau(VBox host, SesiPengguna sesi) {
        Label title = new Label("Pantau Pesanan Berjalan");
        title.getStyleClass().add("section-title");
        Label sub = new Label("Pemantauan pesanan yang sedang berlangsung");
        sub.getStyleClass().add("section-sub");
        VBox head = new VBox(2, title, sub);

        Button btnMuat = new Button("↻ Muat Ulang Pesanan Berjalan");
        btnMuat.getStyleClass().add("btn-purple");

        HBox top = new HBox(12, head, new Region(), btnMuat);
        HBox.setHgrow(top.getChildren().get(1), Priority.ALWAYS);
        top.setAlignment(Pos.CENTER_LEFT);

        ObservableList<LaporanDao.RiwayatPenjualanRow> rows = FXCollections.observableArrayList();
        TableView<LaporanDao.RiwayatPenjualanRow> tbl = new TableView<>(rows);
        tbl.setPlaceholder(
                emptyBox("⏳", "Belum ada pesanan berjalan", "Pesanan baru dari kasir akan muncul otomatis di sini."));
        tbl.setPrefHeight(360);

        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cNo = col("No. Pesanan", r -> r.nomorPesanan());
        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cWkt = col("Waktu", r -> r.waktuPemesanan());
        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cRinc = col("Rincian", r -> r.rincianItem());
        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cTot = col("Total", r -> rupiah(r.totalHarga()));
        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cSt = col("Status", r -> r.statusPesanan());
        tbl.getColumns().setAll(List.of(cNo, cWkt, cRinc, cTot, cSt));
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        Runnable reload = () -> {
            List<LaporanDao.RiwayatPenjualanRow> semua = RoppaDbBridge.muatRiwayatPenjualan(null, null, null, true);
            List<LaporanDao.RiwayatPenjualanRow> aktif = semua.stream()
                    .filter(r -> "BARU".equals(r.statusPesanan()) || "DIPROSES".equals(r.statusPesanan())
                            || "SELESAI".equals(r.statusPesanan()))
                    .toList();
            rows.setAll(aktif);
        };
        btnMuat.setOnAction(e -> reload.run());
        reload.run();

        VBox card = new VBox(16, top, tbl);
        card.getStyleClass().add("surface-card");
        host.getChildren().setAll(card);
    }

    private static void showOwnerRiwayat(VBox host) {
        Label title = new Label("Riwayat & Ringkasan Penjualan");
        title.getStyleClass().add("section-title");
        Label sub = new Label("Lihat transaksi dan ringkasan penjualan berdasarkan periode");
        sub.getStyleClass().add("section-sub");

        DatePicker dpMulai = new DatePicker();
        dpMulai.setPromptText("Periode · Mulai");
        DatePicker dpSelesai = new DatePicker();
        dpSelesai.setPromptText("Selesai");

        ComboBox<String> cmbStatus = new ComboBox<>(
                FXCollections.observableArrayList("SEMUA", "BARU", "DIPROSES", "SELESAI", "DISERAHKAN", "DIBATALKAN"));
        cmbStatus.setValue("SEMUA");

        Button btnTampil = new Button("Tampilkan Riwayat & Ringkasan");
        btnTampil.getStyleClass().add("btn-purple");

        HBox filterBar = new HBox(10, dpMulai, dpSelesai, cmbStatus, btnTampil);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        ObservableList<LaporanDao.RiwayatPenjualanRow> rows = FXCollections.observableArrayList();
        TableView<LaporanDao.RiwayatPenjualanRow> tbl = new TableView<>(rows);
        tbl.setPlaceholder(new Label("Belum ada data riwayat penjualan pada SQL."));
        tbl.setPrefHeight(290);

        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cNo = col("No. Pesanan", r -> r.nomorPesanan());
        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cWkt = col("Waktu", r -> r.waktuPemesanan());
        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cRinc = col("Rincian", r -> r.rincianItem());
        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cTot = col("Total", r -> rupiah(r.totalHarga()));
        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cSt = col("Status", r -> r.statusPesanan());
        tbl.getColumns().setAll(List.of(cNo, cWkt, cRinc, cTot, cSt));
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        VBox topCard = new VBox(14, title, sub, filterBar, tbl);
        topCard.getStyleClass().add("surface-card");

        Label lblRing = new Label("Ringkasan penjualan per produk");
        lblRing.getStyleClass().add("section-title");
        Label lblTotal = new Label("Total: Rp 0");
        lblTotal.getStyleClass().add("role-pill");

        HBox ringHead = new HBox(12, lblRing, new Region(), lblTotal);
        HBox.setHgrow(ringHead.getChildren().get(1), Priority.ALWAYS);
        ringHead.setAlignment(Pos.CENTER_LEFT);

        HBox chips = new HBox(12);
        VBox ringCard = new VBox(12, ringHead, chips);
        ringCard.getStyleClass().add("surface-card");

        Runnable reload = () -> {
            LocalDate mulai = dpMulai.getValue();
            LocalDate selesai = dpSelesai.getValue();
            StatusPesanan st = "SEMUA".equals(cmbStatus.getValue()) ? null
                    : StatusPesanan.valueOf(cmbStatus.getValue());

            List<LaporanDao.RiwayatPenjualanRow> riwayat = RoppaDbBridge.muatRiwayatPenjualan(mulai, selesai, st, true);
            rows.setAll(riwayat);

            List<LaporanDao.RingkasanProdukRow> ring = RoppaDbBridge.muatRingkasanProduk(mulai, selesai, st, false);
            chips.getChildren().clear();
            long grandTotal = 0;
            for (LaporanDao.RingkasanProdukRow p : ring) {
                grandTotal += p.totalOmzet();
                Label nama = new Label(p.namaProduk());
                Label porsi = new Label(p.totalPorsi() + " porsi");
                HBox chip = new HBox(18, nama, porsi);
                chip.setPadding(new Insets(12, 16, 12, 16));
                chip.getStyleClass().add("surface-card");
                chips.getChildren().add(chip);
            }
            lblTotal.setText("Total: " + rupiah(grandTotal));
        };

        btnTampil.setOnAction(e -> reload.run());
        reload.run();

        host.getChildren().setAll(topCard, ringCard);
    }

    private static void showOwnerProduk(VBox host) {
        Label title = new Label("Kelola Data Produk");
        title.getStyleClass().add("section-title");
        Label sub = new Label("Daftar menu produk Roppa berdasarkan kategori (MINUMAN / KUE) dan harga");
        sub.getStyleClass().add("section-sub");

        Button btnTambah = new Button("+ Tambah Produk");
        btnTambah.getStyleClass().add("btn-purple");
        Button btnUbah = new Button("✎ Ubah Produk Terpilih");
        btnUbah.getStyleClass().add("btn-soft");
        Button btnNonaktif = new Button("Nonaktifkan");
        btnNonaktif.getStyleClass().add("btn-peach");
        Button btnMuat = new Button("↻ Muat Ulang");
        btnMuat.getStyleClass().add("btn-soft");

        HBox bar = new HBox(10, btnTambah, btnUbah, btnNonaktif, btnMuat);
        bar.setAlignment(Pos.CENTER_LEFT);

        TextField txtNama = new TextField();
        txtNama.setPromptText("Nama produk");
        txtNama.setPrefWidth(260);
        ComboBox<KategoriProduk> cmbKat = new ComboBox<>(
                FXCollections.observableArrayList(KategoriProduk.MINUMAN, KategoriProduk.KUE));
        cmbKat.setValue(KategoriProduk.MINUMAN);
        cmbKat.setPrefWidth(150);
        TextField txtHarga = new TextField();
        txtHarga.setPromptText("Harga (contoh: 18000)");
        txtHarga.setPrefWidth(180);
        HBox form = new HBox(10, txtNama, cmbKat, txtHarga);
        form.setAlignment(Pos.CENTER_LEFT);

        ObservableList<ProdukDao.ProdukItem> rows = FXCollections.observableArrayList();
        TableView<ProdukDao.ProdukItem> tbl = new TableView<>(rows);
        tbl.setPlaceholder(new Label("Belum ada produk pada tabel SQL produk."));
        tbl.setPrefHeight(340);

        TableColumn<ProdukDao.ProdukItem, String> cId = col("ID", p -> String.valueOf(p.idProduk()));
        TableColumn<ProdukDao.ProdukItem, String> cNama = col("Nama Produk", p -> p.namaProduk());
        TableColumn<ProdukDao.ProdukItem, String> cKat = col("Kategori", p -> p.kategori());
        TableColumn<ProdukDao.ProdukItem, String> cHrg = col("Harga", p -> rupiah(p.harga()));
        TableColumn<ProdukDao.ProdukItem, String> cAkt = col("Aktif", p -> p.aktif() ? "AKTIF" : "NONAKTIF");
        tbl.getColumns().setAll(List.of(cId, cNama, cKat, cHrg, cAkt));
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        Runnable reload = () -> rows.setAll(RoppaDbBridge.muatSemuaProduk(true));

        btnTambah.setOnAction(e -> {
            String namaProduk = txtNama.getText() == null ? "" : txtNama.getText().trim();
            String rawHarga = txtHarga.getText() == null ? "" : txtHarga.getText().trim();
            if (namaProduk.isEmpty()) {
                RoppaDbBridge.alertPeringatan("Input Tidak Valid", "Nama produk wajib diisi.");
                return;
            }
            if (rawHarga.isEmpty()) {
                RoppaDbBridge.alertPeringatan("Input Tidak Valid", "Harga produk wajib diisi (contoh: 18000).");
                return;
            }
            String digitsOnly = rawHarga.replaceAll("(?i)^rp\\s*", "").replaceAll("[.\\s_]", "");
            if (!digitsOnly.matches("\\d+")) {
                RoppaDbBridge.alertPeringatan("Input Tidak Valid",
                        "Harga harus berupa angka (contoh: 18000 atau 18.000).");
                return;
            }
            long h = Long.parseLong(digitsOnly);
            if (h <= 0) {
                RoppaDbBridge.alertPeringatan("Input Tidak Valid", "Harga harus lebih dari 0.");
                return;
            }
            if (RoppaDbBridge.tambahProduk(namaProduk, cmbKat.getValue(), h, true)) {
                txtNama.clear();
                txtHarga.clear();
                reload.run();
            }
        });

        btnUbah.setOnAction(e -> {
            ProdukDao.ProdukItem sel = tbl.getSelectionModel().getSelectedItem();
            if (sel == null)
                return;
            try {
                long h = Long.parseLong(txtHarga.getText().trim());
                if (RoppaDbBridge.ubahProduk(sel.idProduk(), txtNama.getText(), cmbKat.getValue(), h, sel.aktif())) {
                    reload.run();
                }
            } catch (NumberFormatException ex) {
                RoppaDbBridge.alertPeringatan("Input Tidak Valid", "Harga harus berupa angka.");
            }
        });

        btnNonaktif.setOnAction(e -> {
            ProdukDao.ProdukItem sel = tbl.getSelectionModel().getSelectedItem();
            if (sel != null && RoppaDbBridge.ubahStatusProduk(sel.idProduk(), false)) {
                reload.run();
            }
        });

        btnMuat.setOnAction(e -> reload.run());
        reload.run();

        VBox card = new VBox(14, title, sub, bar, form, tbl);
        card.getStyleClass().add("surface-card");
        host.getChildren().setAll(card);
    }

    private static void showOwnerAkun(VBox host, SesiPengguna sesi) {
        Label title = new Label("Kelola Akun Pengguna");
        title.getStyleClass().add("section-title");
        Label sub = new Label("Kelola data pengguna, peran, dan status akun");
        sub.getStyleClass().add("section-sub");

        Button btnMuat = new Button("↻ Muat Ulang");
        btnMuat.getStyleClass().add("btn-soft");
        Button btnHapus = new Button("🗑 Hapus Akun");
        btnHapus.getStyleClass().add("btn-peach");

        ObservableList<PenggunaDao.PenggunaRow> rows = FXCollections.observableArrayList();
        TableView<PenggunaDao.PenggunaRow> tbl = new TableView<>(rows);
        tbl.setPlaceholder(new Label("Belum ada akun pengguna pada SQL."));
        tbl.setPrefHeight(340);

        TableColumn<PenggunaDao.PenggunaRow, String> cId = col("ID", p -> String.valueOf(p.idPengguna()));
        TableColumn<PenggunaDao.PenggunaRow, String> cNama = col("Nama", p -> p.nama());
        TableColumn<PenggunaDao.PenggunaRow, String> cUser = col("Username", p -> p.username());
        TableColumn<PenggunaDao.PenggunaRow, String> cPeran = col("Peran", p -> p.peran().name());
        TableColumn<PenggunaDao.PenggunaRow, String> cAkt = col("Aktif", p -> p.aktif() ? "AKTIF" : "NONAKTIF");
        tbl.getColumns().setAll(List.of(cId, cNama, cUser, cPeran, cAkt));
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        Runnable reload = () -> rows.setAll(RoppaDbBridge.muatSemuaPengguna(true));
        btnMuat.setOnAction(e -> reload.run());
        btnHapus.setOnAction(e -> {
            PenggunaDao.PenggunaRow sel = tbl.getSelectionModel().getSelectedItem();
            if (sel != null && RoppaDbBridge.hapusPengguna(sel.idPengguna(), sesi.idPengguna())) {
                reload.run();
            }
        });
        reload.run();

        VBox card = new VBox(14, title, sub, new HBox(10, btnMuat, btnHapus), tbl);
        card.getStyleClass().add("surface-card");
        host.getChildren().setAll(card);
    }

    // ================= KASIR =================

    private static void showKasirInput(VBox host, SesiPengguna sesi) {
        Label title = new Label("Input Pesanan");
        title.getStyleClass().add("section-title");
        Label sub = new Label("Form input dan pilih produk untuk membuat pesanan");
        sub.getStyleClass().add("section-sub");

        TextField txtNomor = new TextField("RPP-" + LocalDateTime.now().format(NO_FMT));
        txtNomor.setEditable(false);
        Button btnBuatNo = new Button("↻ Buat Nomor Baru");
        btnBuatNo.getStyleClass().add("btn-soft");
        btnBuatNo.setOnAction(e -> txtNomor.setText("RPP-" + LocalDateTime.now().format(NO_FMT)));

        HBox noCard = new HBox(12, new Label("Nomor Pesanan"), txtNomor, new Region(), btnBuatNo);
        HBox.setHgrow(noCard.getChildren().get(2), Priority.ALWAYS);
        noCard.setAlignment(Pos.CENTER_LEFT);
        noCard.getStyleClass().add("surface-card");

        ObservableList<ProdukDao.ProdukItem> katalog = FXCollections.observableArrayList(
                RoppaDbBridge.muatProdukAktif(true));
        ComboBox<ProdukDao.ProdukItem> cmbProduk = new ComboBox<>(katalog);
        if (!katalog.isEmpty())
            cmbProduk.getSelectionModel().selectFirst();

        TextField txtJumlah = new TextField("1");
        txtJumlah.setPrefWidth(80);
        TextField txtCatatan = new TextField();
        txtCatatan.setPromptText("Contoh: Meja 2, less ice");
        Button btnTambah = new Button("🛒 Tambah");
        btnTambah.getStyleClass().add("btn-purple");

        GridPane formGrid = new GridPane();
        formGrid.setHgap(12);
        formGrid.setVgap(6);
        formGrid.add(new Label("Pilih Produk"), 0, 0);
        formGrid.add(new Label("Jumlah"), 1, 0);
        formGrid.add(new Label("Catatan / Meja"), 2, 0);
        formGrid.add(cmbProduk, 0, 1);
        formGrid.add(txtJumlah, 1, 1);
        formGrid.add(txtCatatan, 2, 1);
        formGrid.add(btnTambah, 3, 1);
        formGrid.getStyleClass().add("surface-card");

        ObservableList<KeranjangItem> keranjang = FXCollections.observableArrayList();
        TableView<KeranjangItem> tbl = new TableView<>(keranjang);
        tbl.setPlaceholder(new Label("Belum ada item dipilih pada pesanan ini."));
        tbl.setPrefHeight(175);

        TableColumn<KeranjangItem, String> cProd = col("Produk", k -> k.produk().namaProduk());
        TableColumn<KeranjangItem, String> cKat = col("Kategori", k -> k.produk().kategori());
        TableColumn<KeranjangItem, String> cHrg = col("Harga", k -> rupiah(k.produk().harga()));
        TableColumn<KeranjangItem, String> cJml = col("Jumlah", k -> String.valueOf(k.jumlah()));
        TableColumn<KeranjangItem, String> cCat = col("Catatan", k -> k.catatan().isBlank() ? "-" : k.catatan());
        TableColumn<KeranjangItem, String> cSub = col("Subtotal", k -> rupiah(k.subtotal()));
        tbl.getColumns().setAll(List.of(cProd, cKat, cHrg, cJml, cCat, cSub));
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        Label lblTotal = new Label("Total: Rp 0");
        lblTotal.getStyleClass().add("section-title");

        Runnable refreshTotal = () -> {
            long sum = keranjang.stream().mapToLong(KeranjangItem::subtotal).sum();
            lblTotal.setText("Total: " + rupiah(sum));
        };

        btnTambah.setOnAction(e -> {
            ProdukDao.ProdukItem p = cmbProduk.getValue();
            if (p == null)
                return;
            try {
                int jml = Integer.parseInt(txtJumlah.getText().trim());
                if (jml <= 0) {
                    RoppaDbBridge.alertPeringatan("Jumlah Tidak Valid", "Jumlah harus lebih dari 0.");
                    return;
                }
                keranjang.add(new KeranjangItem(p, jml, txtCatatan.getText().trim()));
                txtCatatan.clear();
                refreshTotal.run();
            } catch (NumberFormatException ex) {
                RoppaDbBridge.alertPeringatan("Input Tidak Valid", "Jumlah harus berupa angka.");
            }
        });

        Button btnUbahJml = new Button("✎ Ubah Jumlah");
        btnUbahJml.getStyleClass().add("btn-soft");
        btnUbahJml.setOnAction(e -> {
            KeranjangItem sel = tbl.getSelectionModel().getSelectedItem();
            if (sel == null)
                return;
            try {
                int jml = Integer.parseInt(txtJumlah.getText().trim());
                if (jml <= 0)
                    return;
                int idx = keranjang.indexOf(sel);
                keranjang.set(idx, new KeranjangItem(sel.produk(), jml, sel.catatan()));
                refreshTotal.run();
            } catch (NumberFormatException ignored) {
            }
        });

        Button btnHapus = new Button("🗑 Hapus Item");
        btnHapus.getStyleClass().add("btn-peach");
        btnHapus.setOnAction(e -> {
            KeranjangItem sel = tbl.getSelectionModel().getSelectedItem();
            if (sel != null) {
                keranjang.remove(sel);
                refreshTotal.run();
            }
        });

        Button btnKirim = new Button("➤ Konfirmasi & Kirim ke Barista");
        btnKirim.getStyleClass().add("btn-purple");
        btnKirim.setOnAction(e -> {
            if (keranjang.isEmpty()) {
                RoppaDbBridge.alertPeringatan("Pesanan Kosong", "Tambahkan minimal 1 item sebelum mengirim.");
                return;
            }
            List<PesananDao.ItemPesananBaru> items = keranjang.stream()
                    .map(k -> new PesananDao.ItemPesananBaru(
                            k.produk().idProduk(), k.produk().namaProduk(), k.jumlah(), k.produk().harga(),
                            k.catatan()))
                    .toList();
            int idBaru = RoppaDbBridge.simpanPesananBaru(txtNomor.getText(), sesi.idPengguna(), items);
            if (idBaru > 0) {
                keranjang.clear();
                refreshTotal.run();
                txtNomor.setText("RPP-" + LocalDateTime.now().format(NO_FMT));
                RoppaDbBridge.alertPeringatan("Berhasil", "Pesanan #" + idBaru + " tersimpan ke SQL (status BARU).");
            }
        });

        HBox footer = new HBox(12, btnUbahJml, btnHapus, new Region(), lblTotal, btnKirim);
        HBox.setHgrow(footer.getChildren().get(2), Priority.ALWAYS);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.getStyleClass().add("surface-card");

        host.getChildren().setAll(new VBox(4, title, sub), noCard, formGrid, new VBox(tbl), footer);
    }

    private static void showKasirPantau(VBox host, SesiPengguna sesi) {
        Label title = new Label("Pantau Status Pesanan");
        title.getStyleClass().add("section-title");
        Label sub = new Label("Pantau status, serahkan pesanan selesai, atau batalkan pesanan");
        sub.getStyleClass().add("section-sub");

        Button btnMuat = new Button("↻ Muat Ulang Status");
        btnMuat.getStyleClass().add("btn-soft");
        Button btnBatal = new Button("⊗ Batalkan Pesanan");
        btnBatal.getStyleClass().add("btn-peach");
        Button btnSerahkan = new Button("🛍 Serahkan Pesanan");
        btnSerahkan.getStyleClass().add("btn-purple");

        ObservableList<LaporanDao.RiwayatPenjualanRow> rows = FXCollections.observableArrayList();
        TableView<LaporanDao.RiwayatPenjualanRow> tbl = new TableView<>(rows);
        tbl.setPlaceholder(new Label("Belum ada pesanan di SQL."));
        tbl.setPrefHeight(360);

        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cNo = col("No. Pesanan", r -> r.nomorPesanan());
        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cWkt = col("Waktu", r -> r.waktuPemesanan());
        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cItem = col("Item & Jumlah", r -> r.rincianItem());
        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cTot = col("Total", r -> rupiah(r.totalHarga()));
        TableColumn<LaporanDao.RiwayatPenjualanRow, String> cSt = col("Status", r -> r.statusPesanan());
        tbl.getColumns().setAll(List.of(cNo, cWkt, cItem, cTot, cSt));
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        Runnable reload = () -> rows.setAll(RoppaDbBridge.muatRiwayatPenjualan(null, null, null, true));

        btnBatal.setOnAction(e -> {
            LaporanDao.RiwayatPenjualanRow sel = tbl.getSelectionModel().getSelectedItem();
            if (sel == null)
                return;
            StatusPesanan lama = StatusPesanan.dariNamaAman(sel.statusPesanan(), StatusPesanan.BARU);
            if (RoppaDbBridge.perbaruiStatus(sel.idPesanan(), lama, StatusPesanan.DIBATALKAN, "Dibatalkan oleh Kasir",
                    sesi.idPengguna(), false)) {
                reload.run();
            }
        });

        btnSerahkan.setOnAction(e -> {
            LaporanDao.RiwayatPenjualanRow sel = tbl.getSelectionModel().getSelectedItem();
            if (sel == null)
                return;
            StatusPesanan lama = StatusPesanan.dariNamaAman(sel.statusPesanan(), StatusPesanan.BARU);
            if (RoppaDbBridge.perbaruiStatus(sel.idPesanan(), lama, StatusPesanan.DISERAHKAN,
                    "Diserahkan kepada pelanggan", sesi.idPengguna(), false)) {
                reload.run();
            }
        });

        btnMuat.setOnAction(e -> reload.run());
        reload.run();

        VBox card = new VBox(14, title, sub, new HBox(10, btnMuat, btnBatal, btnSerahkan), tbl);
        card.getStyleClass().add("surface-card");
        host.getChildren().setAll(card);
    }

    // ================= BARISTA =================

    private static void showBaristaAntrean(VBox host, SesiPengguna sesi) {
        Label title = new Label("Antrean Produksi");
        title.getStyleClass().add("section-title");
        Label sub = new Label("Kelola antrean dan lihat rincian pesanan yang masuk");
        sub.getStyleClass().add("section-sub");

        Button btnMuat = new Button("↻ Muat Ulang Antrean");
        btnMuat.getStyleClass().add("btn-soft");
        Button btnRincian = new Button("◎ Lihat Rincian Pesanan");
        btnRincian.getStyleClass().add("btn-soft");
        Button btnProses = new Button("▶ Tandai DIPROSES");
        btnProses.getStyleClass().add("btn-peach");
        Button btnSelesai = new Button("✓ Tandai SELESAI");
        btnSelesai.getStyleClass().add("btn-purple");

        ObservableList<PesananDao.PesananRow> rows = FXCollections.observableArrayList();
        TableView<PesananDao.PesananRow> tbl = new TableView<>(rows);
        tbl.setPlaceholder(
                emptyBox("☕", "Antrean produksi kosong", "Pesanan yang dikirim kasir akan tampil di daftar antrean."));
        tbl.setPrefHeight(230);

        TableColumn<PesananDao.PesananRow, String> cId = col("ID", p -> String.valueOf(p.idPesanan()));
        TableColumn<PesananDao.PesananRow, String> cNo = col("No. Pesanan", p -> p.nomorPesanan());
        TableColumn<PesananDao.PesananRow, String> cWkt = col("Waktu Masuk", p -> p.waktuPemesanan());
        TableColumn<PesananDao.PesananRow, String> cSt = col("Status Pengerjaan", p -> p.statusPesanan());
        tbl.getColumns().setAll(List.of(cId, cNo, cWkt, cSt));
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        VBox antreanCard = new VBox(14, title, sub, new HBox(10, btnMuat, btnRincian, btnProses, btnSelesai), tbl);
        antreanCard.getStyleClass().add("surface-card");

        ObservableList<PesananDao.DetailPesananRow> detailRows = FXCollections.observableArrayList();
        TableView<PesananDao.DetailPesananRow> tblDetail = new TableView<>(detailRows);
        tblDetail.setPlaceholder(
                new Label("Pilih pesanan dari antrean di atas untuk melihat rincian produk dan catatan."));
        tblDetail.setPrefHeight(170);

        TableColumn<PesananDao.DetailPesananRow, String> dProd = col("Nama Produk", d -> d.namaProduk());
        TableColumn<PesananDao.DetailPesananRow, String> dKat = col("Kategori", d -> d.kategori());
        TableColumn<PesananDao.DetailPesananRow, String> dJml = col("Jumlah", d -> String.valueOf(d.jumlah()));
        TableColumn<PesananDao.DetailPesananRow, String> dCat = col("Catatan",
                d -> d.catatan().isBlank() ? "-" : d.catatan());
        tblDetail.getColumns().setAll(List.of(dProd, dKat, dJml, dCat));
        tblDetail.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        VBox detailCard = new VBox(10, tblDetail);
        detailCard.getStyleClass().add("surface-card");

        Runnable reload = () -> {
            List<PesananDao.PesananRow> aktif = RoppaDbBridge.muatDaftarPesanan(true).stream()
                    .filter(p -> "BARU".equals(p.statusPesanan()) || "DIPROSES".equals(p.statusPesanan()))
                    .toList();
            rows.setAll(aktif);
        };

        Runnable loadDetail = () -> {
            PesananDao.PesananRow sel = tbl.getSelectionModel().getSelectedItem();
            if (sel != null) {
                detailRows.setAll(RoppaDbBridge.muatDetailPesanan(sel.idPesanan(), true));
            }
        };

        btnRincian.setOnAction(e -> loadDetail.run());
        tbl.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null)
                detailRows.setAll(RoppaDbBridge.muatDetailPesanan(n.idPesanan(), false));
        });

        btnProses.setOnAction(e -> {
            PesananDao.PesananRow sel = tbl.getSelectionModel().getSelectedItem();
            if (sel == null)
                return;
            StatusPesanan lama = StatusPesanan.dariNamaAman(sel.statusPesanan(), StatusPesanan.BARU);
            if (RoppaDbBridge.perbaruiStatus(sel.idPesanan(), lama, StatusPesanan.DIPROSES, "Diproses oleh Barista",
                    sesi.idPengguna(), true)) {
                reload.run();
            }
        });

        btnSelesai.setOnAction(e -> {
            PesananDao.PesananRow sel = tbl.getSelectionModel().getSelectedItem();
            if (sel == null)
                return;
            StatusPesanan lama = StatusPesanan.dariNamaAman(sel.statusPesanan(), StatusPesanan.BARU);
            if (RoppaDbBridge.perbaruiStatus(sel.idPesanan(), lama, StatusPesanan.SELESAI,
                    "Selesai dibuat oleh Barista", sesi.idPengguna(), true)) {
                reload.run();
            }
        });

        btnMuat.setOnAction(e -> reload.run());
        reload.run();

        host.getChildren().setAll(antreanCard, detailCard);
    }

    private static void showBaristaRiwayat(VBox host) {
        Label title = new Label("Riwayat Perubahan Status");
        title.getStyleClass().add("section-title");
        Label sub = new Label("Jejak perubahan status pesanan oleh barista");
        sub.getStyleClass().add("section-sub");
        VBox head = new VBox(2, title, sub);

        Button btnMuat = new Button("↻ Muat Ulang Riwayat Status");
        btnMuat.getStyleClass().add("btn-soft");

        HBox top = new HBox(12, head, new Region(), btnMuat);
        HBox.setHgrow(top.getChildren().get(1), Priority.ALWAYS);
        top.setAlignment(Pos.CENTER_LEFT);

        ObservableList<PesananDao.RiwayatStatusRow> rows = FXCollections.observableArrayList();
        TableView<PesananDao.RiwayatStatusRow> tbl = new TableView<>(rows);
        tbl.setPlaceholder(new Label("Belum ada riwayat perubahan status pada SQL riwayat_status."));
        tbl.setPrefHeight(380);

        TableColumn<PesananDao.RiwayatStatusRow, String> cId = col("ID Riwayat", r -> String.valueOf(r.idRiwayat()));
        TableColumn<PesananDao.RiwayatStatusRow, String> cNo = col("No. Pesanan", r -> "ID #" + r.idPesanan());
        TableColumn<PesananDao.RiwayatStatusRow, String> cLama = col("Status Lama", r -> r.statusLama());
        TableColumn<PesananDao.RiwayatStatusRow, String> cBaru = col("Status Baru", r -> r.statusBaru());
        TableColumn<PesananDao.RiwayatStatusRow, String> cWkt = col("Waktu Perubahan", r -> r.waktuPerubahan());
        TableColumn<PesananDao.RiwayatStatusRow, String> cBar = col("Barista", r -> r.namaPengguna());
        tbl.getColumns().setAll(List.of(cId, cNo, cLama, cBaru, cWkt, cBar));
        tbl.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        Runnable reload = () -> rows.setAll(RoppaDbBridge.muatSemuaRiwayat(true));
        btnMuat.setOnAction(e -> reload.run());
        reload.run();

        VBox card = new VBox(16, top, tbl);
        card.getStyleClass().add("surface-card");
        host.getChildren().setAll(card);
    }

    // ================= HELPERS =================

    private static <T> TableColumn<T, String> col(String header, java.util.function.Function<T, String> getter) {
        TableColumn<T, String> c = new TableColumn<>(header);
        c.setCellValueFactory(cell -> new SimpleStringProperty(getter.apply(cell.getValue())));
        return c;
    }

    private static VBox emptyBox(String icon, String judul, String deskripsi) {
        Label ic = new Label(icon);
        Label t = new Label(judul);
        t.getStyleClass().add("section-title");
        Label d = new Label(deskripsi);
        d.getStyleClass().add("section-sub");
        VBox box = new VBox(6, ic, t, d);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private static String rupiah(long nilai) {
        return "Rp " + String.format("%,d", nilai).replace(',', '.');
    }
}